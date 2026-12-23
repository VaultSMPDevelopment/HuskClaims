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

import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.function.Consumer;

public record Button(@NotNull ItemStack icon, @NotNull Kind kind, @NotNull Consumer<ClickType> onClick) {

    public enum Kind {
        DISPLAY, QUICK, ACTION
    }

    @NotNull
    public static Button display(@NotNull ItemStack icon) {
        return new Button(icon, Kind.DISPLAY, click -> {});
    }

    @NotNull
    public static Button quick(@NotNull ItemStack icon, @NotNull Runnable onClick) {
        return quick(icon, click -> onClick.run());
    }

    @NotNull
    public static Button quick(@NotNull ItemStack icon, @NotNull Consumer<ClickType> onClick) {
        return new Button(icon, Kind.QUICK, onClick);
    }

    @NotNull
    public static Button action(@NotNull ItemStack icon, @NotNull Runnable onClick) {
        return new Button(icon, Kind.ACTION, click -> onClick.run());
    }

}
