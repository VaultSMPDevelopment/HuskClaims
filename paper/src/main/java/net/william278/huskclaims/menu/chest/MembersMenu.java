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

import net.william278.huskclaims.claim.Claim;
import net.william278.huskclaims.menu.ClaimMember;
import net.william278.huskclaims.menu.ClaimTarget;
import net.william278.huskclaims.menu.PaperClaimMenus;
import net.william278.huskclaims.trust.Trustable;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

public final class MembersMenu extends PagedChestMenu {

    private final ClaimTarget target;

    public MembersMenu(@NotNull PaperClaimMenus menus, @NotNull Player player, @Nullable ChestMenu parent,
                       @NotNull ClaimTarget target) {
        super(menus, player, parent, "Claim Members");
        this.target = target;
    }

    @Override
    protected boolean draw() {
        final Optional<ClaimTarget.View> view = actions.find(user, target);
        if (view.isEmpty()) {
            return false;
        }

        final Claim claim = view.get().claim();
        this.set(GUIDE_SLOT, Button.display(MenuItems.guide("Claim Members",
                "Players you trust in this claim. Pick one to change what they can do.")));
        this.setContent(
                actions.members(view.get().world(), claim).stream().map(this::entry).toList(),
                MenuItems.empty("No Members Yet", "Claim Members", "Add someone below and pick what they can do here.")
        );
        if (!actions.grantableLevels(user, claim).isEmpty()) {
            this.set(CONTROL_SLOT, this.addButton());
        }
        return true;
    }

    @NotNull
    private Button entry(@NotNull ClaimMember member) {
        return Button.quick(MenuItems.member(member, "", "<yellow_a200>Click to change!"), () -> {
            this.playClick();
            this.edit(member.trustable());
        });
    }

    @NotNull
    private Button addButton() {
        return Button.quick(MenuItems.button(Material.EMERALD, "light_green_a400", "Add Member", "Claim Members",
                "Pick a player, then choose what they can do.", List.of(), "<yellow_a200>Click to add someone!"), () -> {
            this.playClick();
            new PickerMenu(menus, player, this, target, "Add Member", "to pick", actions::trustCandidates, this::edit).open();
        });
    }

    private void edit(@NotNull Trustable trustable) {
        new MemberMenu(menus, player, this, target, trustable).open();
    }

}
