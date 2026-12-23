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

import net.william278.huskclaims.menu.ClaimTarget;
import net.william278.huskclaims.menu.PaperClaimMenus;
import net.william278.huskclaims.trust.Trustable;
import net.william278.huskclaims.user.User;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

public final class BansMenu extends PagedChestMenu {

    private final ClaimTarget target;

    public BansMenu(@NotNull PaperClaimMenus menus, @NotNull Player player, @Nullable ChestMenu parent,
                    @NotNull ClaimTarget target) {
        super(menus, player, parent, "Banned Players");
        this.target = target;
    }

    @Override
    protected boolean draw() {
        final Optional<ClaimTarget.View> view = actions.find(user, target);
        if (view.isEmpty()) {
            return false;
        }

        this.set(GUIDE_SLOT, Button.display(MenuItems.guide("Banned Players", "These players can't enter this claim.")));
        this.setContent(
                actions.banned(view.get().world(), view.get().claim()).stream().map(this::entry).toList(),
                MenuItems.empty("No One Banned", "Banned Players", "Everyone can walk into this claim.")
        );
        this.set(CONTROL_SLOT, Button.quick(MenuItems.button(Material.IRON_BARS, "red_a200", "Ban Player", "Banned Players",
                "Pick a player to keep out of this claim.", List.of(), "<yellow_a200>Click to ban someone!"), () -> {
            this.playClick();
            new PickerMenu(menus, player, this, target, "Ban Player", "to ban", actions::banCandidates, this::ban).open();
        }));
        return true;
    }

    @NotNull
    private Button entry(@NotNull User banned) {
        return Button.action(MenuItems.trustable(banned, banned.getName(), "Banned Players", "", List.of(),
                "<yellow_a200>Click to unban!"), () -> {
            this.playClick();
            actions.unban(user, target, banned, this::refresh);
        });
    }

    private void ban(@NotNull Trustable picked) {
        if (picked instanceof User banned) {
            actions.ban(user, target, banned, this::open);
            return;
        }
        this.open();
    }

}
