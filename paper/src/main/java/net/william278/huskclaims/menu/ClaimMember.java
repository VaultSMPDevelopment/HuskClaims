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
import net.william278.huskclaims.trust.TrustLevel;
import net.william278.huskclaims.trust.TrustTag;
import net.william278.huskclaims.trust.Trustable;
import net.william278.huskclaims.trust.UserGroup;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public record ClaimMember(@NotNull Trustable trustable, @NotNull String name, @Nullable TrustLevel level) {

    @NotNull
    public static ClaimMember of(@NotNull Trustable trustable, @Nullable TrustLevel level, @NotNull HuskClaims plugin) {
        return new ClaimMember(trustable, trustable.getTrustIdentifier(plugin), level);
    }

    @NotNull
    public String kind() {
        return switch (trustable) {
            case UserGroup ignored -> "Player Group";
            case TrustTag ignored -> "Trust Tag";
            default -> "Player";
        };
    }

    @NotNull
    public String access() {
        return level == null ? "None yet" : level.getDisplayName();
    }

}
