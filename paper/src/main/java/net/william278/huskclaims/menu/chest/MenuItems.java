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
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.text.minimessage.tag.standard.StandardTags;
import net.william278.huskclaims.menu.ClaimMember;
import net.william278.huskclaims.trust.TrustLevel;
import net.william278.huskclaims.trust.TrustTag;
import net.william278.huskclaims.trust.Trustable;
import net.william278.huskclaims.trust.UserGroup;
import net.william278.huskclaims.user.User;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class MenuItems {

    private static final int WRAP = 30;
    private static final Map<String, String> PALETTE = Map.of(
            "amber_a400", "#FFC400",
            "cyan_a400", "#00E5FF",
            "light_green_a400", "#76FF03",
            "red_a200", "#FF5252",
            "red_s400", "#EF5350",
            "yellow_a200", "#FFFF00",
            "yellow_s400", "#FFEE58",
            "yellow_s600", "#FDD835",
            "gray_s400", "#BDBDBD",
            "gray_s700", "#616161"
    );
    private static final MiniMessage MM = MiniMessage.builder().tags(TagResolver.builder()
            .resolver(StandardTags.defaults())
            .resolvers(PALETTE.entrySet().stream()
                    .map(color -> TagResolver.resolver(color.getKey(), Tag.styling(TextColor.fromHexString(color.getValue()))))
                    .toList())
            .build()).build();

    public static final ItemStack BORDER = border();

    private MenuItems() {
    }

    @NotNull
    private static ItemStack border() {
        final ItemStack pane = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        pane.editMeta(meta -> {
            meta.displayName(Component.empty());
            meta.setHideTooltip(true);
        });
        return pane;
    }

    @NotNull
    public static Component text(@NotNull String text, @NotNull TagResolver... resolvers) {
        return MM.deserialize(text, resolvers).decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }

    @NotNull
    public static Component stat(@NotNull String label, @NotNull Object value) {
        return text("<white><label>: <amber_a400><value>",
                Placeholder.unparsed("label", label), Placeholder.unparsed("value", value.toString()));
    }

    @NotNull
    public static Component access(@Nullable TrustLevel level) {
        if (level == null) {
            return stat("Access", "None yet");
        }
        return text("<white>Access: <level_color><level>",
                TagResolver.resolver("level_color", Tag.styling(color(level))),
                Placeholder.unparsed("level", level.getDisplayName()));
    }

    @NotNull
    private static TextColor color(@NotNull TrustLevel level) {
        final TextColor color = TextColor.fromHexString(level.getColor());
        return color == null ? TextColor.color(0xFFC400) : color;
    }

    @NotNull
    public static ItemStack button(@NotNull Material material, @NotNull String color, @NotNull String name,
                                   @NotNull String meta, @NotNull String information, @NotNull List<Component> stats,
                                   @Nullable String action) {
        return button(new ItemStack(material), color, name, meta, information, stats, action);
    }

    @NotNull
    private static ItemStack button(@NotNull ItemStack item, @NotNull String color, @NotNull String name,
                                    @NotNull String meta, @NotNull String information, @NotNull List<Component> stats,
                                    @Nullable String action) {
        final List<Component> lore = new ArrayList<>();
        lore.add(text("<gray_s400><line>", Placeholder.unparsed("line", meta)));
        if (!information.isEmpty()) {
            lore.add(Component.empty());
            lore.add(text("<cyan_a400>Information:"));
            lore.addAll(wrap(information));
        }
        if (!stats.isEmpty()) {
            lore.add(Component.empty());
            lore.addAll(stats);
        }
        if (action != null) {
            lore.add(Component.empty());
            lore.add(text(action));
        }

        item.editMeta(itemMeta -> {
            itemMeta.displayName(text("<" + color + "><b><name></b>",
                    Placeholder.unparsed("name", name.toUpperCase(Locale.ENGLISH))));
            itemMeta.lore(lore);
            itemMeta.addItemFlags(ItemFlag.values());
        });
        return item;
    }

    @NotNull
    public static ItemStack trustable(@NotNull Trustable trustable, @NotNull String name, @NotNull String meta,
                                      @NotNull String information, @NotNull List<Component> stats, @Nullable String action) {
        final ItemStack item = switch (trustable) {
            case User user -> head(user);
            case UserGroup ignored -> new ItemStack(Material.WRITABLE_BOOK);
            default -> new ItemStack(Material.NAME_TAG);
        };
        final ItemStack button = button(item, "amber_a400", name, meta, information, stats, action);
        button.editMeta(itemMeta -> itemMeta.displayName(
                text("<amber_a400><b><name></b>", Placeholder.unparsed("name", name))));
        return button;
    }

    @NotNull
    public static ItemStack member(@NotNull ClaimMember member, @NotNull String information, @Nullable String action) {
        return trustable(member.trustable(), member.name(), member.kind(), information,
                List.of(access(member.level())), action);
    }

    @NotNull
    private static ItemStack head(@NotNull User user) {
        final ItemStack head = new ItemStack(Material.PLAYER_HEAD);
        final Player online = Bukkit.getPlayer(user.getUuid());
        // Floodgate UUIDs have no Mojang profile to look up
        if (online == null && user.getUuid().getMostSignificantBits() == 0) {
            return head;
        }
        head.editMeta(SkullMeta.class, meta -> meta.setPlayerProfile(online != null
                ? online.getPlayerProfile() : Bukkit.createProfile(user.getUuid(), null)));
        return head;
    }

    @NotNull
    public static ItemStack guide(@NotNull String name, @NotNull String description) {
        final ItemStack guide = button(Material.KNOWLEDGE_BOOK, "amber_a400", name, "Guide", description, List.of(), null);
        guide.editMeta(meta -> meta.setEnchantmentGlintOverride(true));
        return guide;
    }

    @NotNull
    public static ItemStack empty(@NotNull String name, @NotNull String meta, @NotNull String information) {
        return button(Material.GRAY_DYE, "red_a200", name, meta, information, List.of(), null);
    }

    @NotNull
    public static ItemStack named(@NotNull Material material, @NotNull String name, @NotNull Component... lore) {
        final ItemStack item = new ItemStack(material);
        item.editMeta(meta -> {
            meta.displayName(text(name));
            meta.lore(List.of(lore));
            meta.addItemFlags(ItemFlag.values());
        });
        return item;
    }

    @NotNull
    public static ItemStack glinting(@NotNull ItemStack item, boolean glint) {
        item.editMeta(meta -> meta.setEnchantmentGlintOverride(glint ? true : null));
        return item;
    }

    @NotNull
    private static List<Component> wrap(@NotNull String text) {
        final List<Component> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            if (!line.isEmpty() && line.length() + 1 + word.length() > WRAP) {
                lines.add(text("<white><line>", Placeholder.unparsed("line", line.toString())));
                line = new StringBuilder();
            }
            line.append(line.isEmpty() ? "" : " ").append(word);
        }
        lines.add(text("<white><line>", Placeholder.unparsed("line", line.toString())));
        return lines;
    }

}
