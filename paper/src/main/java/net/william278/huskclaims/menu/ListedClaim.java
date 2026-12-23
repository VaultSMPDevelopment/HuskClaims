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

import net.william278.huskclaims.HuskClaims;
import net.william278.huskclaims.claim.Claim;
import net.william278.huskclaims.user.User;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public record ListedClaim(@NotNull ClaimTarget target, @NotNull Claim claim) {

    @NotNull
    public static List<ListedClaim> ownedBy(@NotNull User owner, @NotNull HuskClaims plugin) {
        return plugin.getClaimWorlds().entrySet().stream()
                .flatMap(world -> world.getValue().getClaimsByUser(owner.getUuid()).stream()
                        .map(claim -> new ListedClaim(ClaimTarget.of(world.getKey(), claim), claim)))
                .toList();
    }

    @NotNull
    public static List<ListedClaim> subclaims(@NotNull ClaimTarget target, @NotNull HuskClaims plugin) {
        return target.resolve(plugin).stream()
                .flatMap(view -> view.claim().getChildren().stream())
                .map(claim -> new ListedClaim(ClaimTarget.of(target.world(), claim), claim))
                .toList();
    }

}
