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

import net.william278.cloplib.operation.OperationType;
import net.william278.huskclaims.menu.ClaimFlag;
import net.william278.huskclaims.menu.ClaimTarget;
import net.william278.huskclaims.menu.PaperClaimMenus;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class FlagsMenu extends PagedChestMenu {

    private final ClaimTarget target;
    private Filter filter = Filter.ALL;

    public FlagsMenu(@NotNull PaperClaimMenus menus, @NotNull Player player, @Nullable ChestMenu parent,
                     @NotNull ClaimTarget target) {
        super(menus, player, parent, target.isWilderness() ? "Wilderness Flags" : "Claim Flags");
        this.target = target;
    }

    @Override
    protected boolean draw() {
        final Optional<ClaimTarget.View> view = actions.find(user, target);
        if (view.isEmpty()) {
            return false;
        }

        final Collection<OperationType> allowed = actions.allowedFlags(view.get());
        this.set(GUIDE_SLOT, Button.display(target.isWilderness()
                ? MenuItems.guide("Wilderness Flags", "What everyone can do in this world outside of claims.")
                : MenuItems.guide("Claim Flags", "What can happen here, and what players you haven't trusted can do.")));
        this.setContent(
                actions.flags(user).stream()
                        .filter(type -> filter.includes(ClaimFlag.of(type)))
                        .map(type -> this.entry(type, allowed.contains(type))).toList(),
                MenuItems.empty("No Flags", "Claim Flags", "You can't change any of these flags.")
        );
        this.set(CONTROL_SLOT, this.cycleButton(Material.HOPPER, "Show", Filter.values(), filter, Filter::getLabel,
                selected -> this.filter = selected));
        return true;
    }

    @NotNull
    private Button entry(@NotNull OperationType type, boolean allowed) {
        final ClaimFlag flag = ClaimFlag.of(type);
        return Button.quick(MenuItems.glinting(MenuItems.button(
                flag.icon(), allowed ? "light_green_a400" : "red_a200", flag.title(),
                flag.group() == ClaimFlag.Group.WORLD ? "World Flag" : "Visitor Flag", flag.description(),
                List.of(MenuItems.text(allowed ? "<white>Status: <light_green_a400>Allowed" : "<white>Status: <red_a200>Blocked")),
                allowed ? "<yellow_a200>Click to block!" : "<yellow_a200>Click to allow!"
        ), allowed), () -> {
            this.playClick();
            actions.setFlags(user, target, Map.of(type, !allowed));
            this.refresh();
        });
    }

    private enum Filter {
        ALL("Everything"), WORLD("World"), VISITORS("Visitors");

        private final String label;

        Filter(@NotNull String label) {
            this.label = label;
        }

        @NotNull
        private String getLabel() {
            return label;
        }

        private boolean includes(@NotNull ClaimFlag flag) {
            return this == ALL || flag.group().name().equals(this.name());
        }
    }

}
