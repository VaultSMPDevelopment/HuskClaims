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
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.MenuType;
import org.bukkit.inventory.view.AnvilView;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;
import java.util.function.Consumer;

public final class NamePrompt {

    public static final int RESULT_SLOT = 2;

    private final Player player;
    private final Consumer<String> onText;
    private final Runnable onCancel;
    private final AnvilView view;
    private String submitted = "";

    public NamePrompt(@NotNull Player player, @NotNull String title, @NotNull Consumer<String> onText, @NotNull Runnable onCancel) {
        this.player = player;
        this.onText = onText;
        this.onCancel = onCancel;
        this.view = MenuType.ANVIL.create(player, Component.text(title));
    }

    public void open() {
        view.getTopInventory().setItem(0, MenuItems.named(Material.PAPER, ""));
        player.openInventory(view);
    }

    public boolean uses(@NotNull Inventory inventory) {
        return view.getTopInventory().equals(inventory);
    }

    @NotNull
    private String text() {
        return Objects.requireNonNullElse(view.getRenameText(), "").trim();
    }

    @NotNull
    public ItemStack resultIcon() {
        view.setRepairCost(0);
        return this.text().isEmpty()
                ? MenuItems.named(Material.RED_DYE, "<red_a200><b>TYPE A NAME</b>")
                : MenuItems.named(Material.LIME_DYE, "<light_green_a400><b>CONFIRM</b>", MenuItems.text("<yellow_a200>Click to confirm!"));
    }

    public boolean submit() {
        if (!submitted.isEmpty()) {
            return false;
        }
        this.submitted = this.text();
        if (submitted.isEmpty()) {
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.5f, 0.8f);
            return false;
        }
        player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 0.6f, 1.4f);
        return true;
    }

    public void finish() {
        player.closeInventory();
        onText.accept(submitted);
    }

    // An anvil hands its contents to the player when it closes, so empty it first
    public void closed(boolean byPlayer) {
        view.getTopInventory().clear();
        if (byPlayer && submitted.isEmpty()) {
            onCancel.run();
        }
    }

}
