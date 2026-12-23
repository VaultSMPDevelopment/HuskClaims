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
import net.william278.huskclaims.user.OnlineUser;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Optional;
import java.util.function.BiFunction;
import java.util.function.Consumer;

public final class PickerMenu extends PagedChestMenu {

    private final ClaimTarget target;
    private final String title;
    private final String verb;
    private final BiFunction<OnlineUser, Claim, List<Trustable>> candidates;
    private final Consumer<Trustable> onPick;

    public PickerMenu(@NotNull PaperClaimMenus menus, @NotNull Player player, @NotNull ChestMenu parent,
                      @NotNull ClaimTarget target, @NotNull String title, @NotNull String verb,
                      @NotNull BiFunction<OnlineUser, Claim, List<Trustable>> candidates, @NotNull Consumer<Trustable> onPick) {
        super(menus, player, parent, title);
        this.target = target;
        this.title = title;
        this.verb = verb;
        this.candidates = candidates;
        this.onPick = onPick;
    }

    @Override
    protected boolean draw() {
        final Optional<ClaimTarget.View> view = actions.find(user, target);
        if (view.isEmpty()) {
            return false;
        }

        this.set(GUIDE_SLOT, Button.display(MenuItems.guide(title,
                "Pick someone who is online, or type the name of someone who isn't.")));
        this.setContent(
                candidates.apply(user, view.get().claim()).stream().map(this::entry).toList(),
                MenuItems.empty("No One To Pick", title, "Type a player's name below instead.")
        );
        this.set(CONTROL_SLOT, Button.quick(MenuItems.button(Material.WRITABLE_BOOK, "light_green_a400", "Type a Name", title,
                "Find a player who isn't online.", List.of(), "<yellow_a200>Click to type!"), () -> {
            this.playClick();
            menus.prompt(player, "Player Name", this::typed, this::open);
        }));
        return true;
    }

    @NotNull
    private Button entry(@NotNull Trustable trustable) {
        final ClaimMember member = ClaimMember.of(trustable, null, plugin);
        return Button.quick(MenuItems.trustable(trustable, member.name(), member.kind(), "", List.of(),
                "<yellow_a200>Click " + verb + "!"), () -> {
            this.playClick();
            onPick.accept(trustable);
        });
    }

    private void typed(@NotNull String name) {
        actions.lookup(user, target, name, found -> plugin.runSync(player,
                () -> found.ifPresentOrElse(onPick, this::open)));
    }

}
