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
import org.apache.commons.text.WordUtils;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.jetbrains.annotations.NotNull;

import java.time.format.DateTimeFormatter;
import java.util.Locale;

public final class ClaimText {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH);

    private ClaimText() {
    }

    @NotNull
    public static String title(@NotNull ClaimWorld world, @NotNull Claim claim, @NotNull HuskClaims plugin) {
        if (claim.isAdminClaim()) {
            return claim.isChildClaim() ? "Admin Subclaim" : "Admin Claim";
        }
        return "%s's %s".formatted(claim.getOwnerName(world, plugin), claim.isChildClaim() ? "Subclaim" : "Claim");
    }

    @NotNull
    public static String location(@NotNull String world, @NotNull Claim claim) {
        final Region.Point center = claim.getRegion().getCenter();
        return "%s %d, %d".formatted(world(world), center.getBlockX(), center.getBlockZ());
    }

    @NotNull
    public static String size(@NotNull Claim claim) {
        final Region region = claim.getRegion();
        return "%d x %d (%,d blocks)".formatted(region.getLongestEdge(), region.getShortestEdge(), region.getSurfaceArea());
    }

    public static int memberCount(@NotNull Claim claim) {
        return claim.getTrustedUsers().size() + claim.getTrustedGroups().size() + claim.getTrustedTags().size();
    }

    @NotNull
    public static String created(@NotNull Claim claim) {
        return claim.getCreationTime().map(DATE::format).orElse("Unknown");
    }

    @NotNull
    public static String world(@NotNull String name) {
        return switch (environment(name)) {
            case NORMAL -> name.equals("world") ? "Overworld" : WordUtils.capitalizeFully(name.replaceAll("[_/.-]", " "));
            case NETHER -> "Nether";
            case THE_END -> "The End";
            case CUSTOM -> WordUtils.capitalizeFully(name.replaceAll("[_/.-]", " "));
        };
    }

    @NotNull
    public static Material worldIcon(@NotNull String name) {
        return switch (environment(name)) {
            case NETHER -> Material.NETHERRACK;
            case THE_END -> Material.END_STONE;
            default -> Material.GRASS_BLOCK;
        };
    }

    @NotNull
    private static World.Environment environment(@NotNull String name) {
        final World world = Bukkit.getWorld(name);
        return world == null ? World.Environment.NORMAL : world.getEnvironment();
    }

}
