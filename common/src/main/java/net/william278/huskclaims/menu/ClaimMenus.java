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

import net.william278.huskclaims.claim.Claim;
import net.william278.huskclaims.claim.ClaimWorld;
import net.william278.huskclaims.user.OnlineUser;
import net.william278.huskclaims.user.User;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public interface ClaimMenus {

    // Returns false, without opening anything, if the user can't manage any part of the claim
    boolean openClaim(@NotNull OnlineUser user, @NotNull ClaimWorld world, @NotNull Claim claim);

    void openMembers(@NotNull OnlineUser user, @NotNull ClaimWorld world, @NotNull Claim claim);

    void openBans(@NotNull OnlineUser user, @NotNull ClaimWorld world, @NotNull Claim claim);

    // No claim means the flags of the wilderness
    void openFlags(@NotNull OnlineUser user, @NotNull ClaimWorld world, @Nullable Claim claim);

    void openClaims(@NotNull OnlineUser user, @NotNull User owner);

}
