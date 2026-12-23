/*
 * This file is part of HuskClaims, licensed under the Apache License 2.0.
 *
 *  Copyright (c) William278 <will27528@gmail.com>
 *  Copyright (c) contributors
 *
 *  Licensed under the Apache License, Version 2.0 (the "License");
 *  you may not use this file except in compliance with the License.
 *  You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 *  Unless required by applicable law or agreed to in writing, software
 *  distributed under the License is distributed on an "AS IS" BASIS,
 *  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *  See the License for the specific language governing permissions and
 *  limitations under the License.
 */

package net.william278.huskclaims.menu.chest;

import net.kyori.adventure.text.Component;
import net.william278.huskclaims.PaperHuskClaims;
import net.william278.huskclaims.menu.ClaimActions;
import net.william278.huskclaims.menu.PaperClaimMenus;
import net.william278.huskclaims.user.OnlineUser;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.Duration;
import java.util.List;
import java.util.function.Function;

public abstract class ChestMenu implements InventoryHolder {

    // Bedrock clients only render 3 and 6 row chests
    private static final int SIZE = 54;
    private static final int BACK_SLOT = 45;
    private static final Duration DISARM_AFTER = Duration.ofSeconds(3);

    protected final PaperClaimMenus menus;
    protected final PaperHuskClaims plugin;
    protected final ClaimActions actions;
    protected final Player player;
    protected final OnlineUser user;
    private final @Nullable ChestMenu parent;
    private final Inventory inventory;
    private final Button[] buttons = new Button[SIZE];
    private @Nullable String armed;
    private long armedUntil;

    protected ChestMenu(@NotNull PaperClaimMenus menus, @NotNull Player player, @Nullable ChestMenu parent,
                        @NotNull String title) {
        this.menus = menus;
        this.plugin = menus.getPlugin();
        this.actions = menus.getActions();
        this.player = player;
        this.user = plugin.getOnlineUser(player);
        this.parent = parent;
        this.inventory = Bukkit.createInventory(this, SIZE, Component.text(title));
    }

    // Returning false closes the menu, and the one it was opened from
    protected abstract boolean draw();

    public final void open() {
        plugin.runSync(player, () -> {
            if (player.isOnline() && this.redraw()) {
                player.openInventory(inventory);
            }
        });
    }

    protected final void refresh() {
        plugin.runSync(player, () -> {
            if (this.isOpen()) {
                this.redraw();
            }
        });
    }

    private boolean isOpen() {
        return this.openHolder() == this;
    }

    @Nullable
    private InventoryHolder openHolder() {
        return player.isOnline() ? player.getOpenInventory().getTopInventory().getHolder(false) : null;
    }

    private boolean redraw() {
        for (int slot = 0; slot < SIZE; slot++) {
            buttons[slot] = null;
            inventory.setItem(slot, MenuItems.BORDER);
        }
        this.set(BACK_SLOT, this.backButton());
        if (this.draw()) {
            return true;
        }
        if (this.openHolder() instanceof ChestMenu) {
            player.closeInventory();
        }
        return false;
    }

    protected final void set(int slot, @NotNull Button button) {
        buttons[slot] = button;
        inventory.setItem(slot, button.icon());
    }

    protected final void clear(int slot) {
        inventory.setItem(slot, null);
    }

    protected final void setRow(int row, @NotNull List<Button> items) {
        final int step = items.size() <= 4 ? 2 : 1;
        final int first = (8 - (items.size() - 1) * step) / 2;
        for (int i = 0; i < items.size(); i++) {
            this.set(row * 9 + first + i * step, items.get(i));
        }
    }

    public final void click(int slot, @NotNull ClickType click) {
        final Button button = slot >= 0 && slot < SIZE ? buttons[slot] : null;
        if (button != null && menus.tryClick(player, button.kind())) {
            button.onClick().accept(click);
        }
    }

    // Destructive buttons turn into red dye on the first click and only run on a second one
    @NotNull
    protected final Button confirmTwice(@NotNull String key, @NotNull Function<Boolean, ItemStack> render, @NotNull Runnable onConfirm) {
        final boolean isArmed = key.equals(armed) && System.currentTimeMillis() < armedUntil;
        final ItemStack icon = render.apply(isArmed);
        return Button.quick(isArmed ? icon.withType(Material.RED_DYE) : icon, () -> {
            this.playClick();
            if (key.equals(armed) && System.currentTimeMillis() < armedUntil) {
                this.armed = null;
                onConfirm.run();
                return;
            }
            this.armed = key;
            this.armedUntil = System.currentTimeMillis() + DISARM_AFTER.toMillis();
            this.refresh();
            menus.runLater(player, DISARM_AFTER.plusMillis(100), this::refresh);
        });
    }

    @NotNull
    private Button backButton() {
        return Button.quick(MenuItems.named(Material.FLOWER_BANNER_PATTERN,
                parent == null ? "<yellow_s600>Exit Menu" : "<yellow_s600>← Previous Menu"), this::back);
    }

    protected final void back() {
        this.playClick();
        if (parent == null) {
            player.closeInventory();
            return;
        }
        parent.open();
    }

    protected final void playClick() {
        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.5f, 1.0f);
    }

    @NotNull
    @Override
    public final Inventory getInventory() {
        return inventory;
    }

}
