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
import net.william278.huskclaims.menu.ClaimTarget;
import net.william278.huskclaims.menu.ClaimText;
import net.william278.huskclaims.menu.PaperClaimMenus;
import net.william278.huskclaims.menu.ListedClaim;
import net.william278.huskclaims.user.User;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Supplier;

public final class ClaimListMenu extends PagedChestMenu {

    private final String title;
    private final String guide;
    private final Supplier<List<ListedClaim>> claims;
    private Sort sort = Sort.NEWEST;

    private ClaimListMenu(@NotNull PaperClaimMenus menus, @NotNull Player player, @Nullable ChestMenu parent,
                          @NotNull String title, @NotNull String guide, @NotNull Supplier<List<ListedClaim>> claims) {
        super(menus, player, parent, title);
        this.title = title;
        this.guide = guide;
        this.claims = claims;
    }

    @NotNull
    public static ClaimListMenu ownedBy(@NotNull PaperClaimMenus menus, @NotNull Player player, @NotNull User owner) {
        final boolean own = owner.getUuid().equals(player.getUniqueId());
        return new ClaimListMenu(
                menus, player, null, own ? "Your Claims" : owner.getName() + "'s Claims",
                own ? "All of your claims. Pick one to manage it from here."
                        : "All of %s's claims. Pick one to look at it.".formatted(owner.getName()),
                () -> ListedClaim.ownedBy(owner, menus.getPlugin())
        );
    }

    @NotNull
    public static ClaimListMenu subclaims(@NotNull PaperClaimMenus menus, @NotNull Player player, @NotNull ChestMenu parent,
                                          @NotNull ClaimTarget target) {
        return new ClaimListMenu(
                menus, player, parent, "Subclaims", "Areas in this claim with their own members and flags.",
                () -> ListedClaim.subclaims(target, menus.getPlugin())
        );
    }

    @Override
    protected boolean draw() {
        this.set(GUIDE_SLOT, Button.display(MenuItems.guide(title, guide)));
        this.setContent(
                claims.get().stream().sorted(sort.order).map(this::entry).toList(),
                MenuItems.empty("No Claims Yet", title, "Type /claim and a radius to protect the land around you.")
        );
        this.set(CONTROL_SLOT, this.cycleButton(Material.COMPARATOR, "Sort", Sort.values(), sort, Sort::getLabel,
                selected -> this.sort = selected));
        return true;
    }

    @NotNull
    private Button entry(@NotNull ListedClaim listed) {
        final ItemStack icon = MenuItems.button(ClaimText.worldIcon(listed.target().world()), "amber_a400",
                ClaimText.location(listed.target().world(), listed.claim()),
                listed.claim().isChildClaim() ? "Subclaim" : "Claim", "",
                stats(null, listed.claim()), "<yellow_a200>Click to open!");
        return Button.quick(icon, () -> {
            this.playClick();
            new ClaimMenu(menus, player, this, listed.target()).open();
        });
    }

    @NotNull
    static List<Component> stats(@Nullable String world, @NotNull Claim claim) {
        final List<Component> stats = new ArrayList<>();
        if (world != null) {
            stats.add(MenuItems.stat("Location", ClaimText.location(world, claim)));
        }
        stats.add(MenuItems.stat("Size", ClaimText.size(claim)));
        stats.add(MenuItems.stat("Members", ClaimText.memberCount(claim)));
        if (!claim.getChildren().isEmpty()) {
            stats.add(MenuItems.stat("Subclaims", claim.getChildren().size()));
        }
        stats.add(MenuItems.stat("Created", ClaimText.created(claim)));
        return stats;
    }

    private enum Sort {
        NEWEST("Newest", Comparator.comparing((ListedClaim listed) -> listed.claim().getCreationTime().orElse(null),
                Comparator.nullsFirst(Comparator.naturalOrder())).reversed()),
        LARGEST("Largest", Comparator.comparingInt((ListedClaim listed) -> listed.claim().getRegion().getSurfaceArea()).reversed());

        private final String label;
        private final Comparator<ListedClaim> order;

        Sort(@NotNull String label, @NotNull Comparator<ListedClaim> order) {
            this.label = label;
            this.order = order;
        }

        @NotNull
        private String getLabel() {
            return label;
        }
    }

}
