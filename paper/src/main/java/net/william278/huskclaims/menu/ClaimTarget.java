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
import net.william278.huskclaims.claim.ClaimWorld;
import net.william278.huskclaims.claim.Region;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

// Menus keep this instead of the claim, which can be resized, deleted or reloaded while they are open.
// Without a region it points at the wilderness of the world.
public record ClaimTarget(@NotNull String world, @Nullable Region region, @Nullable Region parent) {

    @NotNull
    public static ClaimTarget of(@NotNull String world, @Nullable Claim claim) {
        return new ClaimTarget(
                world,
                claim == null ? null : claim.getRegion(),
                claim == null ? null : claim.getParent().map(Claim::getRegion).orElse(null)
        );
    }

    public boolean isWilderness() {
        return region == null;
    }

    public Optional<View> resolve(@NotNull HuskClaims plugin) {
        final Optional<ClaimWorld> claimWorld = plugin.getClaimWorld(world);
        if (region == null) {
            return claimWorld.map(found -> new View(found, null));
        }
        return claimWorld.flatMap(found -> this.find(found).map(claim -> new View(found, claim)));
    }

    private Optional<Claim> find(@NotNull ClaimWorld claimWorld) {
        final Region top = parent == null ? region : parent;
        final Optional<Claim> claim = claimWorld.getParentClaimAt(top.getCenter())
                .filter(found -> found.getRegion().equals(top));
        if (parent == null) {
            return claim;
        }
        return claim.flatMap(found -> found.getChildren().stream()
                .filter(child -> child.getRegion().equals(region)).findFirst());
    }

    public record View(@NotNull ClaimWorld world, @Nullable Claim claim) {
    }

}
