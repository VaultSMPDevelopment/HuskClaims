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

import net.william278.huskclaims.command.TrustCommand;
import net.william278.huskclaims.command.UnTrustCommand;
import net.william278.huskclaims.menu.ClaimMember;
import net.william278.huskclaims.menu.ClaimTarget;
import net.william278.huskclaims.menu.PaperClaimMenus;
import net.william278.huskclaims.trust.TrustLevel;
import net.william278.huskclaims.trust.Trustable;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

import static net.william278.cloplib.operation.OperationType.BLOCK_PLACE;
import static net.william278.cloplib.operation.OperationType.CONTAINER_OPEN;

public final class MemberMenu extends ChestMenu {

    private final ClaimTarget target;
    private final Trustable trustable;

    public MemberMenu(@NotNull PaperClaimMenus menus, @NotNull Player player, @NotNull ChestMenu parent,
                      @NotNull ClaimTarget target, @NotNull Trustable trustable) {
        super(menus, player, parent, "Claim Member");
        this.target = target;
        this.trustable = trustable;
    }

    @Override
    protected boolean draw() {
        final Optional<ClaimTarget.View> view = actions.find(user, target);
        if (view.isEmpty()) {
            return false;
        }

        final TrustLevel current = actions.level(view.get().claim(), trustable).orElse(null);
        this.set(4, Button.display(MenuItems.member(ClaimMember.of(trustable, current, plugin),
                "Pick what they can do below.", null)));
        this.setRow(2, actions.grantableLevels(user, view.get().claim()).stream()
                .map(level -> this.levelButton(level, current)).toList());
        if (current != null && actions.canUse(UnTrustCommand.class, user, view.get().claim())) {
            this.set(40, this.removeButton());
        }
        return true;
    }

    @NotNull
    private Button levelButton(@NotNull TrustCommand command, @Nullable TrustLevel current) {
        final TrustLevel level = command.getLevel();
        final boolean selected = current != null && current.getId().equals(level.getId());
        return Button.action(MenuItems.glinting(MenuItems.button(icon(level), "light_green_a400", level.getDisplayName(), "Access",
                level.getDescription(), List.of(), selected ? "<light_green_a400>✔ Selected!" : "<yellow_a200>Click to select!"
        ), selected), () -> {
            this.playClick();
            if (!selected) {
                actions.trust(user, target, trustable, command, this::back);
            }
        });
    }

    @NotNull
    private Button removeButton() {
        return Button.action(MenuItems.button(Material.BARRIER, "red_a200", "Remove", "Claim Members",
                "Take away their access to this claim.", List.of(), "<yellow_a200>Click to remove them!"), () -> {
            this.playClick();
            actions.untrust(user, target, trustable, this::back);
        });
    }

    @NotNull
    private static Material icon(@NotNull TrustLevel level) {
        if (level.getPrivileges().contains(TrustLevel.Privilege.MANAGE_TRUSTEES)) {
            return Material.NETHER_STAR;
        }
        if (level.getFlags().contains(BLOCK_PLACE)) {
            return Material.BRICKS;
        }
        return level.getFlags().contains(CONTAINER_OPEN) ? Material.CHEST : Material.OAK_DOOR;
    }

}
