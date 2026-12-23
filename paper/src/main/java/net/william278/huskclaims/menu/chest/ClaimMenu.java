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
import net.william278.huskclaims.claim.Claim;
import net.william278.huskclaims.claim.ClaimWorld;
import net.william278.huskclaims.menu.ClaimTarget;
import net.william278.huskclaims.menu.ClaimText;
import net.william278.huskclaims.menu.PaperClaimMenus;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class ClaimMenu extends ChestMenu {

    private final ClaimTarget target;

    public ClaimMenu(@NotNull PaperClaimMenus menus, @NotNull Player player, @Nullable ChestMenu parent,
                     @NotNull ClaimTarget target) {
        super(menus, player, parent, "Claim");
        this.target = target;
    }

    @Override
    protected boolean draw() {
        final Optional<ClaimTarget.View> view = actions.find(user, target);
        if (view.isEmpty()) {
            return false;
        }

        final Claim claim = view.get().claim();
        this.set(4, Button.display(this.info(view.get().world(), claim)));
        this.setRow(2, this.pages(claim));
        this.setRow(4, this.settings(claim));
        return true;
    }

    @NotNull
    private ItemStack info(@NotNull ClaimWorld world, @NotNull Claim claim) {
        final String title = ClaimText.title(world, claim, plugin);
        final List<Component> stats = ClaimListMenu.stats(target.world(), claim);
        return claim.getOwner()
                .map(owner -> MenuItems.trustable(actions.user(world, owner), title, "Claim", "", stats, null))
                .orElseGet(() -> MenuItems.button(Material.BEDROCK, "amber_a400", title, "Claim", "", stats, null));
    }

    @NotNull
    private List<Button> pages(@NotNull Claim claim) {
        final List<Button> pages = new ArrayList<>();
        if (actions.canManageMembers(user, claim)) {
            pages.add(this.page(Material.PLAYER_HEAD, "light_green_a400", "Members",
                    "See who you trust here and change what they can do.",
                    List.of(MenuItems.stat("Members", ClaimText.memberCount(claim))),
                    () -> new MembersMenu(menus, player, this, target).open()));
        }
        if (actions.canManageFlags(user, claim)) {
            pages.add(this.page(Material.REDSTONE_TORCH, "amber_a400", "Claim Flags",
                    "Choose what can happen here, like PvP, mobs and explosions.", List.of(),
                    () -> new FlagsMenu(menus, player, this, target).open()));
        }
        if (actions.canBan(user, claim)) {
            pages.add(this.page(Material.IRON_BARS, "red_a200", "Banned Players",
                    "Keep players out of this claim.",
                    List.of(MenuItems.stat("Banned", claim.getBannedUsers().size())),
                    () -> new BansMenu(menus, player, this, target).open()));
        }
        if (!claim.getChildren().isEmpty()) {
            pages.add(this.page(Material.OAK_FENCE, "cyan_a400", "Subclaims",
                    "Areas in this claim with their own members and flags.",
                    List.of(MenuItems.stat("Subclaims", claim.getChildren().size())),
                    () -> ClaimListMenu.subclaims(menus, player, this, target).open()));
        }
        return pages;
    }

    @NotNull
    private Button page(@NotNull Material material, @NotNull String color, @NotNull String name,
                        @NotNull String information, @NotNull List<Component> stats, @NotNull Runnable open) {
        return Button.quick(MenuItems.button(material, color, name, "Claim", information, stats, "<yellow_a200>Click to open!"), () -> {
            this.playClick();
            open.run();
        });
    }

    @NotNull
    private List<Button> settings(@NotNull Claim claim) {
        final List<Button> settings = new ArrayList<>();
        if (actions.canSetPrivate(user, claim)) {
            final boolean isPrivate = claim.isPrivateClaim();
            settings.add(this.toggle(isPrivate ? Material.IRON_DOOR : Material.OAK_DOOR, "Private Claim", isPrivate,
                    isPrivate ? "Only members can walk in." : "Anyone can walk in.",
                    () -> actions.setPrivate(user, target, !isPrivate, this::refresh)));
        }
        if (actions.canSetInherit(user, claim)) {
            final boolean inherit = claim.isInheritParent();
            settings.add(this.toggle(Material.CHAIN_COMMAND_BLOCK, "Share Members", inherit,
                    inherit ? "Members of the main claim can use this subclaim too."
                            : "Only members added to this subclaim can use it.",
                    () -> actions.setInherit(user, target, !inherit, this::refresh)));
        }
        if (actions.canDelete(user, claim)) {
            final int subclaims = claim.getChildren().size();
            settings.add(this.confirmTwice("delete", isArmed -> MenuItems.button(
                    Material.TNT, "red_a200", claim.isChildClaim() ? "Delete Subclaim" : "Delete Claim", "Claim",
                    subclaims == 0 ? "The land will no longer be protected."
                            : "The land and its %d subclaims will no longer be protected.".formatted(subclaims),
                    List.of(), isArmed ? "<red_a200>Click again to confirm!" : "<yellow_a200>Click to delete!"
            ), () -> {
                player.closeInventory();
                actions.delete(user, target);
            }));
        }
        return settings;
    }

    @NotNull
    private Button toggle(@NotNull Material material, @NotNull String name, boolean enabled, @NotNull String information,
                          @NotNull Runnable onClick) {
        return Button.action(MenuItems.button(material, enabled ? "light_green_a400" : "red_a200", name, "Claim", information,
                List.of(MenuItems.text(enabled ? "<white>Status: <light_green_a400>On" : "<white>Status: <red_a200>Off")),
                enabled ? "<yellow_a200>Click to turn off!" : "<yellow_a200>Click to turn on!"), () -> {
            this.playClick();
            onClick.run();
        });
    }

}
