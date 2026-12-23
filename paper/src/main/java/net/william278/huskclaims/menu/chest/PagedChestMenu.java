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
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.william278.huskclaims.menu.PaperClaimMenus;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

public abstract class PagedChestMenu extends ChestMenu {

    protected static final int GUIDE_SLOT = 4;
    protected static final int CONTROL_SLOT = 49;
    private static final int PREVIOUS_SLOT = 48;
    private static final int NEXT_SLOT = 50;
    private static final int EMPTY_SLOT = 22;
    private static final int ROWS = 4;
    private static final int COLUMNS = 7;
    private static final int PER_PAGE = ROWS * COLUMNS;

    private int page;

    protected PagedChestMenu(@NotNull PaperClaimMenus menus, @NotNull Player player, @Nullable ChestMenu parent,
                             @NotNull String title) {
        super(menus, player, parent, title);
    }

    protected final void setContent(@NotNull List<Button> content, @NotNull ItemStack empty) {
        final int pages = Math.max(1, (content.size() + PER_PAGE - 1) / PER_PAGE);
        this.page = Math.clamp(page, 0, pages - 1);
        for (int i = 0; i < PER_PAGE; i++) {
            final int slot = (1 + i / COLUMNS) * 9 + 1 + i % COLUMNS;
            final int index = page * PER_PAGE + i;
            if (index < content.size()) {
                this.set(slot, content.get(index));
            } else {
                this.clear(slot);
            }
        }

        if (content.isEmpty()) {
            this.set(EMPTY_SLOT, Button.display(empty));
        }
        if (pages > 1) {
            this.set(PREVIOUS_SLOT, this.pageButton(page - 1, pages, "← Previous Page", "No Previous Page"));
            this.set(NEXT_SLOT, this.pageButton(page + 1, pages, "Next Page ➜", "No Next Page"));
        }
    }

    protected final void resetPage() {
        this.page = 0;
    }

    @NotNull
    private Button pageButton(int target, int pages, @NotNull String name, @NotNull String none) {
        if (target < 0 || target >= pages) {
            return Button.display(MenuItems.named(Material.ARROW, "<red_s400>" + none));
        }
        return Button.quick(MenuItems.named(Material.ARROW, "<yellow_s400>" + name, MenuItems.text(
                "<gray_s400>Page: <white><page>/<pages>",
                Placeholder.unparsed("page", Integer.toString(target + 1)),
                Placeholder.unparsed("pages", Integer.toString(pages))
        )), () -> {
            this.playPageTurn(target > page);
            this.page = target;
            this.refresh();
        });
    }

    @NotNull
    protected final <T> Button cycleButton(@NotNull Material material, @NotNull String title, @NotNull T[] values,
                                           @NotNull T current, @NotNull Function<T, String> label, @NotNull Consumer<T> onSelect) {
        final List<Component> options = new ArrayList<>();
        for (T value : values) {
            options.add(MenuItems.text(value.equals(current) ? "<cyan_a400>» <white><name>" : "<gray_s700>» <gray_s400><name>",
                    Placeholder.unparsed("name", label.apply(value))));
        }
        options.add(Component.empty());
        final boolean bedrock = menus.isBedrock(player);
        if (bedrock) {
            options.add(MenuItems.text("<yellow_a200>Click to switch!"));
        } else {
            options.add(MenuItems.text("<yellow_a200>Left-Click for the next!"));
            options.add(MenuItems.text("<yellow_a200>Right-Click for the previous!"));
        }
        return Button.quick(MenuItems.button(material, "cyan_a400", title + ": " + label.apply(current), title, "", options, null), click -> {
            final boolean backwards = click.isRightClick() && !bedrock;
            this.playPageTurn(!backwards);
            onSelect.accept(values[Math.floorMod(List.of(values).indexOf(current) + (backwards ? -1 : 1), values.length)]);
            this.resetPage();
            this.refresh();
        });
    }

    private void playPageTurn(boolean forward) {
        player.playSound(player.getLocation(), Sound.ITEM_BOOK_PAGE_TURN, 0.9f, forward ? 1.1f : 0.9f);
    }

}
