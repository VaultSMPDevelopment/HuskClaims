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

package net.william278.huskclaims.menu;

import lombok.Getter;
import net.william278.huskclaims.PaperHuskClaims;
import net.william278.huskclaims.claim.Claim;
import net.william278.huskclaims.claim.ClaimWorld;
import net.william278.huskclaims.hook.GeyserHook;
import net.william278.huskclaims.menu.chest.BansMenu;
import net.william278.huskclaims.menu.chest.Button;
import net.william278.huskclaims.menu.chest.ChestMenu;
import net.william278.huskclaims.menu.chest.ClaimListMenu;
import net.william278.huskclaims.menu.chest.ClaimMenu;
import net.william278.huskclaims.menu.chest.FlagsMenu;
import net.william278.huskclaims.menu.chest.MembersMenu;
import net.william278.huskclaims.menu.chest.NamePrompt;
import net.william278.huskclaims.menu.form.ClaimForms;
import net.william278.huskclaims.user.BukkitUser;
import net.william278.huskclaims.user.OnlineUser;
import net.william278.huskclaims.user.User;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;

public final class PaperClaimMenus implements ClaimMenus, Listener {

    private static final long CLICK_GAP_MILLIS = 100;
    private static final long ACTION_GAP_MILLIS = 500;

    @Getter
    private final PaperHuskClaims plugin;
    @Getter
    private final ClaimActions actions;
    private final Map<UUID, Clicks> clicks = new ConcurrentHashMap<>();
    private final Map<UUID, NamePrompt> prompts = new ConcurrentHashMap<>();
    private @Nullable ClaimForms forms;

    public PaperClaimMenus(@NotNull PaperHuskClaims plugin) {
        this.plugin = plugin;
        this.actions = new ClaimActions(plugin);
    }

    @Override
    public boolean openClaim(@NotNull OnlineUser user, @NotNull ClaimWorld world, @NotNull Claim claim) {
        if (!actions.canManageAnything(user, claim)) {
            return false;
        }
        final ClaimTarget target = this.target(world, claim);
        this.open(user, (forms, player) -> forms.claim(player, target, null), player -> this.claimMenu(player, target));
        return true;
    }

    @Override
    public void openMembers(@NotNull OnlineUser user, @NotNull ClaimWorld world, @NotNull Claim claim) {
        final ClaimTarget target = this.target(world, claim);
        this.open(user, (forms, player) -> forms.members(player, target, () -> forms.claim(player, target, null)),
                player -> new MembersMenu(this, player, this.claimMenu(player, target), target));
    }

    @Override
    public void openBans(@NotNull OnlineUser user, @NotNull ClaimWorld world, @NotNull Claim claim) {
        final ClaimTarget target = this.target(world, claim);
        this.open(user, (forms, player) -> forms.bans(player, target, () -> forms.claim(player, target, null)),
                player -> new BansMenu(this, player, this.claimMenu(player, target), target));
    }

    @Override
    public void openFlags(@NotNull OnlineUser user, @NotNull ClaimWorld world, @Nullable Claim claim) {
        final ClaimTarget target = this.target(world, claim);
        this.open(user, (forms, player) -> forms.flags(player, target, null),
                player -> new FlagsMenu(this, player, claim == null ? null : this.claimMenu(player, target), target));
    }

    @Override
    public void openClaims(@NotNull OnlineUser user, @NotNull User owner) {
        this.open(user, (forms, player) -> forms.claims(player, owner),
                player -> ClaimListMenu.ownedBy(this, player, owner));
    }

    @NotNull
    private ClaimTarget target(@NotNull ClaimWorld world, @Nullable Claim claim) {
        return ClaimTarget.of(world.getName(plugin), claim);
    }

    @NotNull
    private ClaimMenu claimMenu(@NotNull Player player, @NotNull ClaimTarget target) {
        return new ClaimMenu(this, player, null, target);
    }

    private void open(@NotNull OnlineUser user, @NotNull BiConsumer<ClaimForms, Player> form,
                      @NotNull Function<Player, ChestMenu> menu) {
        final Player player = ((BukkitUser) user).getBukkitPlayer();
        plugin.runSync(player, () -> {
            if (plugin.getSettings().getMenus().isBedrockForms() && this.isBedrock(player)) {
                form.accept(this.forms(), player);
                return;
            }
            menu.apply(player).open();
        });
    }

    // Created on first use, since the class needs Floodgate to be installed
    @NotNull
    private ClaimForms forms() {
        if (forms == null) {
            this.forms = new ClaimForms(this);
        }
        return forms;
    }

    public boolean isBedrock(@NotNull Player player) {
        return plugin.getHook(GeyserHook.class).map(hook -> hook.isBedrockPlayer(player.getUniqueId())).orElse(false);
    }

    public void prompt(@NotNull Player player, @NotNull String title, @NotNull Consumer<String> onText, @NotNull Runnable onCancel) {
        plugin.runSync(player, () -> {
            final NamePrompt prompt = new NamePrompt(player, title, onText, onCancel);
            prompts.put(player.getUniqueId(), prompt);
            prompt.open();
        });
    }

    public void runLater(@NotNull Player player, @NotNull Duration delay, @NotNull Runnable runnable) {
        player.getScheduler().runDelayed(plugin, task -> runnable.run(), null, delay.toMillis() / 50);
    }

    // Shared by every button, so hopping between them can't dodge it. Only actions wait for the last action, or
    // opening a menu and quickly choosing something in it would swallow the click
    public boolean tryClick(@NotNull Player player, @NotNull Button.Kind kind) {
        if (kind == Button.Kind.DISPLAY) {
            return false;
        }
        final long now = System.currentTimeMillis();
        final Clicks last = clicks.getOrDefault(player.getUniqueId(), new Clicks(0, 0));
        final boolean action = kind == Button.Kind.ACTION;
        if (now - last.any() < CLICK_GAP_MILLIS || action && now - last.action() < ACTION_GAP_MILLIS) {
            return false;
        }
        clicks.put(player.getUniqueId(), new Clicks(now, action ? now : last.action()));
        return true;
    }

    private record Clicks(long any, long action) {
    }

    // Bukkit skips listeners of a plugin that is disabling, so prompts have to be emptied here instead of in onClose
    public void closeAll() {
        plugin.getServer().getOnlinePlayers().forEach(player -> {
            final Inventory top = player.getOpenInventory().getTopInventory();
            final NamePrompt prompt = this.promptIn(player, top);
            if (prompt != null) {
                prompt.closed(false);
            }
            if (prompt != null || top.getHolder(false) instanceof ChestMenu) {
                player.closeInventory();
            }
        });
    }

    @Nullable
    private NamePrompt promptIn(@NotNull Player player, @NotNull Inventory inventory) {
        final NamePrompt prompt = prompts.get(player.getUniqueId());
        return prompt != null && prompt.uses(inventory) ? prompt : null;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onClick(@NotNull InventoryClickEvent e) {
        final Player player = (Player) e.getWhoClicked();
        final Inventory top = e.getView().getTopInventory();
        final NamePrompt prompt = this.promptIn(player, top);
        if (prompt != null) {
            e.setCancelled(true);
            if (e.getRawSlot() == NamePrompt.RESULT_SLOT && prompt.submit()) {
                plugin.runSync(player, prompt::finish);
            }
            return;
        }
        if (top.getHolder(false) instanceof ChestMenu menu) {
            e.setCancelled(true);
            if (e.getClick() != ClickType.DOUBLE_CLICK && e.getRawSlot() < top.getSize()) {
                menu.click(e.getRawSlot(), e.getClick());
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onDrag(@NotNull InventoryDragEvent e) {
        final Inventory top = e.getView().getTopInventory();
        if (top.getHolder(false) instanceof ChestMenu || this.promptIn((Player) e.getWhoClicked(), top) != null) {
            e.setCancelled(true);
        }
    }

    @EventHandler
    public void onPrepareAnvil(@NotNull PrepareAnvilEvent e) {
        final NamePrompt prompt = this.promptIn((Player) e.getView().getPlayer(), e.getInventory());
        if (prompt != null) {
            e.setResult(prompt.resultIcon());
        }
    }

    @EventHandler
    public void onClose(@NotNull InventoryCloseEvent e) {
        final NamePrompt prompt = this.promptIn((Player) e.getPlayer(), e.getInventory());
        if (prompt != null) {
            prompts.remove(e.getPlayer().getUniqueId());
            prompt.closed(e.getReason() == InventoryCloseEvent.Reason.PLAYER);
        }
    }

    @EventHandler
    public void onQuit(@NotNull PlayerQuitEvent e) {
        clicks.remove(e.getPlayer().getUniqueId());
        prompts.remove(e.getPlayer().getUniqueId());
    }

}
