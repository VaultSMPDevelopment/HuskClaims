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

import net.william278.cloplib.operation.OperationType;
import org.apache.commons.text.WordUtils;
import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

public record ClaimFlag(@NotNull String id, @NotNull Group group, @NotNull Material icon, @NotNull String title,
                        @NotNull String description) {

    public enum Group {
        WORLD, VISITORS
    }

    private static final List<ClaimFlag> KNOWN = List.of(
            world("player_damage_player", Material.DIAMOND_SWORD, "PvP", "Players can fight each other."),
            world("monster_spawn", Material.ZOMBIE_HEAD, "Monster Spawning", "Monsters can spawn."),
            world("passive_mob_spawn", Material.COW_SPAWN_EGG, "Animal Spawning", "Animals can spawn."),
            world("monster_damage_terrain", Material.CREEPER_HEAD, "Mob Griefing", "Mobs can break or change blocks."),
            world("explosion_damage_terrain", Material.TNT, "Explosion Damage", "Explosions can break blocks."),
            world("explosion_damage_entity", Material.TNT_MINECART, "Explosions Hurt Mobs", "Explosions can hurt animals and other entities."),
            world("fire_burn", Material.FLINT_AND_STEEL, "Fire Burns Blocks", "Fire can burn blocks away."),
            world("fire_spread", Material.BLAZE_POWDER, "Fire Spread", "Fire can spread to nearby blocks."),
            world("redstone_actuate", Material.PISTON, "Pistons & Dispensers", "Pistons, dispensers and droppers work."),
            visitors("block_break", Material.IRON_PICKAXE, "Break Blocks", "Anyone can break blocks."),
            visitors("block_place", Material.BRICKS, "Place Blocks", "Anyone can place blocks."),
            visitors("container_open", Material.CHEST, "Open Containers", "Anyone can open chests and other containers."),
            visitors("block_interact", Material.OAK_DOOR, "Use Blocks", "Anyone can use doors and other blocks."),
            visitors("redstone_interact", Material.LEVER, "Use Redstone", "Anyone can use buttons, levers and pressure plates."),
            visitors("entity_interact", Material.LEAD, "Use Mobs & Entities", "Anyone can interact with mobs and entities."),
            visitors("farm_block_break", Material.WHEAT, "Harvest Crops", "Anyone can break crops."),
            visitors("farm_block_place", Material.WHEAT_SEEDS, "Plant Crops", "Anyone can plant crops."),
            visitors("farm_block_interact", Material.BONE_MEAL, "Use Crops", "Anyone can interact with crops and farmland."),
            visitors("player_damage_monster", Material.BOW, "Fight Monsters", "Anyone can hurt monsters."),
            visitors("player_damage_entity", Material.BEEF, "Hurt Animals", "Anyone can hurt animals and other entities."),
            visitors("player_damage_persistent_entity", Material.NAME_TAG, "Hurt Named Mobs", "Anyone can hurt named and persistent mobs."),
            visitors("fill_bucket", Material.BUCKET, "Fill Buckets", "Anyone can pick up water and lava."),
            visitors("empty_bucket", Material.WATER_BUCKET, "Empty Buckets", "Anyone can place water and lava."),
            visitors("place_hanging_entity", Material.ITEM_FRAME, "Hang Decorations", "Anyone can place item frames and paintings."),
            visitors("break_hanging_entity", Material.PAINTING, "Break Decorations", "Anyone can break item frames and paintings."),
            visitors("place_vehicle", Material.OAK_BOAT, "Place Vehicles", "Anyone can place boats and minecarts."),
            visitors("break_vehicle", Material.MINECART, "Break Vehicles", "Anyone can break boats and minecarts."),
            visitors("use_spawn_egg", Material.EGG, "Use Spawn Eggs", "Anyone can use spawn eggs."),
            visitors("ender_pearl_teleport", Material.ENDER_PEARL, "Ender Pearls", "Anyone can teleport in with ender pearls."),
            visitors("start_raid", Material.BELL, "Start Raids", "Anyone can start a raid."),
            visitors("set_home", Material.WHITE_BED, "Set Homes", "Anyone can set a home.")
    );

    private static final Map<String, ClaimFlag> BY_ID = KNOWN.stream()
            .collect(Collectors.toMap(ClaimFlag::id, Function.identity()));
    private static final Map<String, Integer> ORDER = IntStream.range(0, KNOWN.size()).boxed()
            .collect(Collectors.toMap(i -> KNOWN.get(i).id(), Function.identity()));

    @NotNull
    private static ClaimFlag world(@NotNull String id, @NotNull Material icon, @NotNull String title, @NotNull String description) {
        return new ClaimFlag(id, Group.WORLD, icon, title, description);
    }

    @NotNull
    private static ClaimFlag visitors(@NotNull String id, @NotNull Material icon, @NotNull String title, @NotNull String description) {
        return new ClaimFlag(id, Group.VISITORS, icon, title, description);
    }

    @NotNull
    public static ClaimFlag of(@NotNull OperationType type) {
        final String id = type.getKey().value();
        final ClaimFlag known = BY_ID.get(id);
        return known != null ? known : visitors(
                id, Material.PAPER, WordUtils.capitalizeFully(id.replaceAll("[_/.-]", " ")), "Added by another plugin."
        );
    }

    public static int order(@NotNull OperationType type) {
        return ORDER.getOrDefault(type.getKey().value(), KNOWN.size());
    }

}
