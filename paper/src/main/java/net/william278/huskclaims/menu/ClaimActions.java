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
import net.william278.huskclaims.PaperHuskClaims;
import net.william278.huskclaims.claim.Claim;
import net.william278.huskclaims.claim.ClaimWorld;
import net.william278.huskclaims.command.ClaimBanCommand;
import net.william278.huskclaims.command.ClaimFlagsCommand;
import net.william278.huskclaims.command.ClaimPrivateCommand;
import net.william278.huskclaims.command.InClaimCommand;
import net.william278.huskclaims.command.RestrictClaimCommand;
import net.william278.huskclaims.command.TrustCommand;
import net.william278.huskclaims.command.TrustListCommand;
import net.william278.huskclaims.command.UnClaimCommand;
import net.william278.huskclaims.command.UnTrustCommand;
import net.william278.huskclaims.trust.TrustLevel;
import net.william278.huskclaims.trust.TrustTag;
import net.william278.huskclaims.trust.Trustable;
import net.william278.huskclaims.trust.UserGroup;
import net.william278.huskclaims.user.OnlineUser;
import net.william278.huskclaims.user.User;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.Predicate;

public final class ClaimActions {

    private static final String CLAIM_CHANGED = "[Error:](#ff3300) [This claim was changed or deleted. Open the menu again.](#ff7e5e)";

    private final PaperHuskClaims plugin;
    private final Set<String> queuedSaves = ConcurrentHashMap.newKeySet();

    public ClaimActions(@NotNull PaperHuskClaims plugin) {
        this.plugin = plugin;
    }

    public Optional<ClaimTarget.View> find(@NotNull OnlineUser user, @NotNull ClaimTarget target) {
        final Optional<ClaimTarget.View> view = target.resolve(plugin);
        if (view.isEmpty()) {
            user.sendMessage(plugin.getLocales().format(CLAIM_CHANGED));
        }
        return view;
    }

    public <C extends InClaimCommand> boolean canUse(@NotNull Class<C> type, @NotNull OnlineUser user, @NotNull Claim claim) {
        return plugin.getCommand(type).map(command -> command.canUseIn(user, claim)).orElse(false);
    }

    public boolean canManageMembers(@NotNull OnlineUser user, @NotNull Claim claim) {
        return canUse(TrustListCommand.class, user, claim);
    }

    public boolean canBan(@NotNull OnlineUser user, @NotNull Claim claim) {
        return canUse(ClaimBanCommand.class, user, claim);
    }

    public boolean canSetPrivate(@NotNull OnlineUser user, @NotNull Claim claim) {
        return canUse(ClaimPrivateCommand.class, user, claim);
    }

    public boolean canSetInherit(@NotNull OnlineUser user, @NotNull Claim claim) {
        return claim.isChildClaim() && canUse(RestrictClaimCommand.class, user, claim);
    }

    public boolean canDelete(@NotNull OnlineUser user, @NotNull Claim claim) {
        return canUse(UnClaimCommand.class, user, claim);
    }

    public boolean canManageFlags(@NotNull OnlineUser user, @Nullable Claim claim) {
        return plugin.getCommand(ClaimFlagsCommand.class)
                .filter(command -> user.hasPermission(command.getPermission()))
                .map(command -> command.canManageFlagsIn(user, claim))
                .orElse(false);
    }

    public boolean canManageAnything(@NotNull OnlineUser user, @NotNull Claim claim) {
        return canManageMembers(user, claim) || canManageFlags(user, claim) || canBan(user, claim)
                || canSetPrivate(user, claim) || canSetInherit(user, claim) || canDelete(user, claim);
    }

    @NotNull
    public List<ClaimMember> members(@NotNull ClaimWorld world, @NotNull Claim claim) {
        final List<ClaimMember> members = new ArrayList<>();
        claim.getTrustedUsers().forEach((uuid, level) -> members.add(member(user(world, uuid), level)));
        claim.getOwner().ifPresent(owner -> claim.getTrustedGroups().forEach((name, level) -> members.add(member(
                plugin.getUserGroup(owner, name).orElseGet(() -> new UserGroup(owner, name, List.of())), level
        ))));
        claim.getTrustedTags().forEach((name, level) -> members.add(member(
                plugin.getTrustTag(name).orElseGet(() -> TrustTag.getDeletedTag(name)), level
        )));
        members.sort(Comparator
                .comparingInt((ClaimMember member) -> member.level() == null ? 0 : -member.level().getWeight())
                .thenComparing(ClaimMember::name, String.CASE_INSENSITIVE_ORDER));
        return members;
    }

    @NotNull
    private ClaimMember member(@NotNull Trustable trustable, @NotNull String levelId) {
        return ClaimMember.of(trustable, plugin.getTrustLevel(levelId).orElse(null), plugin);
    }

    @NotNull
    public Optional<TrustLevel> level(@NotNull Claim claim, @NotNull Trustable trustable) {
        final String id = switch (trustable) {
            case User user -> claim.getTrustedUsers().get(user.getUuid());
            case UserGroup group -> claim.getTrustedGroups().get(group.name());
            case TrustTag tag -> claim.getTrustedTags().get(tag.getName());
            default -> null;
        };
        return Optional.ofNullable(id).flatMap(plugin::getTrustLevel);
    }

    @NotNull
    public User user(@NotNull ClaimWorld world, @NotNull UUID uuid) {
        return world.getUser(uuid).orElseGet(() -> User.of(uuid, uuid.toString().substring(0, 8)));
    }

    @NotNull
    public List<User> banned(@NotNull ClaimWorld world, @NotNull Claim claim) {
        return claim.getBannedUsers().keySet().stream()
                .map(uuid -> user(world, uuid))
                .sorted(Comparator.comparing(User::getName, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    @NotNull
    public List<TrustCommand> grantableLevels(@NotNull OnlineUser user, @NotNull Claim claim) {
        return plugin.getCommands().stream()
                .filter(TrustCommand.class::isInstance).map(TrustCommand.class::cast)
                .filter(command -> command.canUseIn(user, claim))
                .sorted(Comparator.comparing(TrustCommand::getLevel))
                .toList();
    }

    @NotNull
    public List<Trustable> trustCandidates(@NotNull OnlineUser user, @NotNull Claim claim) {
        final List<Trustable> candidates = new ArrayList<>(onlineOthers(user, claim,
                other -> !claim.getTrustedUsers().containsKey(other.getUuid()) && !claim.isUserBanned(other)));
        if (plugin.getSettings().getUserGroups().isEnabled()) {
            claim.getOwner().map(plugin::getUserGroups).ifPresent(groups -> groups.stream()
                    .filter(group -> !claim.getTrustedGroups().containsKey(group.name()))
                    .sorted(Comparator.comparing(UserGroup::name)).forEach(candidates::add));
        }
        if (plugin.getSettings().getTrustTags().isEnabled()) {
            plugin.getTrustTags().stream()
                    .filter(tag -> tag.canUse(user) && !claim.getTrustedTags().containsKey(tag.getName()))
                    .sorted(Comparator.comparing(TrustTag::getName)).forEach(candidates::add);
        }
        return candidates;
    }

    @NotNull
    public List<Trustable> banCandidates(@NotNull OnlineUser user, @NotNull Claim claim) {
        return List.copyOf(onlineOthers(user, claim, other -> !claim.isUserBanned(other)));
    }

    @NotNull
    private Collection<OnlineUser> onlineOthers(@NotNull OnlineUser user, @NotNull Claim claim, @NotNull Predicate<User> filter) {
        return plugin.getOnlineUsers().stream()
                .filter(other -> !other.equals(user) && user.canSee(other))
                .filter(other -> !claim.getOwner().map(other.getUuid()::equals).orElse(false))
                .filter(filter)
                .sorted(Comparator.comparing(User::getName, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    @NotNull
    public List<OperationType> flags(@NotNull OnlineUser user) {
        final boolean redstone = plugin.getSettings().getClaims().isRestrictRedstone();
        return plugin.getCommand(ClaimFlagsCommand.class).map(command -> plugin.getOperationListener()
                        .getRegisteredOperationTypes().stream()
                        .filter(type -> redstone || !type.equals(OperationType.REDSTONE_ACTUATE))
                        .filter(type -> command.canManageFlag(user, type))
                        .sorted(Comparator.comparingInt(ClaimFlag::order))
                        .toList())
                .orElse(List.of());
    }

    @NotNull
    public Collection<OperationType> allowedFlags(@NotNull ClaimTarget.View view) {
        return view.claim() == null ? view.world().getWildernessFlags() : view.claim().getDefaultFlags();
    }

    public void trust(@NotNull OnlineUser user, @NotNull ClaimTarget target, @NotNull Trustable trustable,
                      @NotNull TrustCommand level, @NotNull Runnable onDone) {
        run(user, target, level, (command, view) ->
                command.setTrust(user, trustable, view.world(), view.claim(), onDone));
    }

    public void untrust(@NotNull OnlineUser user, @NotNull ClaimTarget target, @NotNull Trustable trustable,
                        @NotNull Runnable onDone) {
        run(user, target, UnTrustCommand.class, (command, view) ->
                command.removeTrust(user, trustable, view.world(), view.claim(), onDone));
    }

    public void ban(@NotNull OnlineUser user, @NotNull ClaimTarget target, @NotNull User banned, @NotNull Runnable onDone) {
        run(user, target, ClaimBanCommand.class, (command, view) ->
                command.banUser(user, view.world(), view.claim(), banned, onDone));
    }

    public void unban(@NotNull OnlineUser user, @NotNull ClaimTarget target, @NotNull User banned, @NotNull Runnable onDone) {
        run(user, target, ClaimBanCommand.class, (command, view) ->
                command.unBanUser(user, view.world(), view.claim(), banned, onDone));
    }

    public void setPrivate(@NotNull OnlineUser user, @NotNull ClaimTarget target, boolean value, @NotNull Runnable onDone) {
        run(user, target, ClaimPrivateCommand.class, (command, view) ->
                command.setPrivate(user, view.world(), view.claim(), value, onDone));
    }

    public void setInherit(@NotNull OnlineUser user, @NotNull ClaimTarget target, boolean value, @NotNull Runnable onDone) {
        run(user, target, RestrictClaimCommand.class, (command, view) -> {
            command.execute(user, view.world(), view.claim(), new String[]{value ? "on" : "off"});
            onDone.run();
        });
    }

    public void delete(@NotNull OnlineUser user, @NotNull ClaimTarget target) {
        run(user, target, UnClaimCommand.class, (command, view) ->
                command.execute(user, view.world(), view.claim(), new String[]{"confirm"}));
    }

    public void setFlags(@NotNull OnlineUser user, @NotNull ClaimTarget target, @NotNull Map<OperationType, Boolean> flags) {
        final Optional<ClaimFlagsCommand> command = plugin.getCommand(ClaimFlagsCommand.class);
        final Optional<ClaimTarget.View> view = find(user, target);
        if (command.isEmpty() || view.isEmpty()) {
            return;
        }
        if (!canManageFlags(user, view.get().claim())) {
            sendNoPrivilege(user);
            return;
        }
        flags.forEach((type, value) -> {
            if (command.get().canManageFlag(user, type)) {
                command.get().setFlag(view.get().world(), view.get().claim(), type, value);
            }
        });
        queueSave(target.world(), view.get().world());
    }

    public void lookup(@NotNull OnlineUser user, @NotNull ClaimTarget target, @NotNull String name,
                       @NotNull Consumer<Optional<Trustable>> onDone) {
        plugin.runAsync(() -> onDone.accept(find(user, target)
                .flatMap(view -> plugin.getCommand(TrustListCommand.class)
                        .flatMap(command -> command.resolveTrustable(user, name, view.claim())))));
    }

    // Saving rewrites the whole claim world, so quick toggles share one save
    private void queueSave(@NotNull String name, @NotNull ClaimWorld world) {
        if (!queuedSaves.add(name)) {
            return;
        }
        plugin.runQueued(() -> {
            queuedSaves.remove(name);
            plugin.getDatabase().updateClaimWorld(world);
        });
    }

    private <C extends InClaimCommand> void run(@NotNull OnlineUser user, @NotNull ClaimTarget target, @NotNull Class<C> type,
                                                @NotNull Action<C> action) {
        plugin.getCommand(type).ifPresent(command -> run(user, target, command, action));
    }

    // The claim and the user's rights can change while a menu is open, so both are checked again here
    private <C extends InClaimCommand> void run(@NotNull OnlineUser user, @NotNull ClaimTarget target, @NotNull C command,
                                                @NotNull Action<C> action) {
        plugin.runAsync(() -> find(user, target).ifPresent(view -> {
            if (!command.canUseIn(user, view.claim())) {
                sendNoPrivilege(user);
                return;
            }
            action.run(command, view);
        }));
    }

    private void sendNoPrivilege(@NotNull OnlineUser user) {
        plugin.getLocales().getLocale("no_claim_privilege").ifPresent(user::sendMessage);
    }

    private interface Action<C> {
        void run(@NotNull C command, @NotNull ClaimTarget.View view);
    }

}
