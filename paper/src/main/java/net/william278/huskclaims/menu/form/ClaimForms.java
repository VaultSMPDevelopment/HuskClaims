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

package net.william278.huskclaims.menu.form;

import net.william278.cloplib.operation.OperationType;
import net.william278.huskclaims.PaperHuskClaims;
import net.william278.huskclaims.claim.Claim;
import net.william278.huskclaims.command.TrustCommand;
import net.william278.huskclaims.command.UnTrustCommand;
import net.william278.huskclaims.menu.ClaimActions;
import net.william278.huskclaims.menu.ClaimFlag;
import net.william278.huskclaims.menu.ClaimMember;
import net.william278.huskclaims.menu.ClaimTarget;
import net.william278.huskclaims.menu.ClaimText;
import net.william278.huskclaims.menu.ListedClaim;
import net.william278.huskclaims.menu.PaperClaimMenus;
import net.william278.huskclaims.trust.TrustLevel;
import net.william278.huskclaims.trust.Trustable;
import net.william278.huskclaims.user.OnlineUser;
import net.william278.huskclaims.user.User;
import org.bukkit.entity.Player;
import org.geysermc.cumulus.form.CustomForm;
import org.geysermc.cumulus.form.ModalForm;
import org.geysermc.cumulus.form.SimpleForm;
import org.geysermc.cumulus.form.util.FormBuilder;
import org.geysermc.floodgate.api.FloodgateApi;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.stream.Stream;

public final class ClaimForms {

    // Gray is unreadable on Bedrock's buttons, so it is only used for body text
    private static final String LABEL = "§7";
    private static final String VALUE = "§f";
    private static final String ERROR = "§c";
    private static final String BUTTON_NOTE = "\n§8";
    private static final String DANGER = "§4";
    private static final String NO_PLAYER_OPTION = "Pick a player";

    private final PaperHuskClaims plugin;
    private final ClaimActions actions;

    public ClaimForms(@NotNull PaperClaimMenus menus) {
        this.plugin = menus.getPlugin();
        this.actions = menus.getActions();
    }

    public void claim(@NotNull Player player, @NotNull ClaimTarget target, @Nullable Runnable back) {
        final OnlineUser user = plugin.getOnlineUser(player);
        actions.find(user, target).ifPresent(view -> {
            final Claim claim = view.claim();
            final Runnable reopen = () -> this.claim(player, target, back);
            final ButtonForm form = new ButtonForm(player, ClaimText.title(view.world(), claim, plugin), this.details(target, claim));
            if (actions.canManageMembers(user, claim)) {
                form.button("Members" + BUTTON_NOTE + ClaimText.memberCount(claim) + " trusted",
                        () -> this.members(player, target, reopen));
            }
            if (actions.canManageFlags(user, claim)) {
                form.button("Claim Flags" + BUTTON_NOTE + "PvP, mobs, explosions and more",
                        () -> this.flags(player, target, reopen));
            }
            if (actions.canBan(user, claim)) {
                form.button("Banned Players" + BUTTON_NOTE + claim.getBannedUsers().size() + " banned",
                        () -> this.bans(player, target, reopen));
            }
            if (!claim.getChildren().isEmpty()) {
                form.button("Subclaims" + BUTTON_NOTE + claim.getChildren().size() + " in this claim",
                        () -> this.subclaims(player, target, reopen));
            }
            if (actions.canSetPrivate(user, claim)) {
                final boolean isPrivate = claim.isPrivateClaim();
                form.button("Private Claim: " + (isPrivate ? "On" : "Off") + BUTTON_NOTE
                                + (isPrivate ? "Only members can walk in" : "Anyone can walk in"),
                        () -> actions.setPrivate(user, target, !isPrivate, () -> this.sync(player, reopen)));
            }
            if (actions.canSetInherit(user, claim)) {
                final boolean inherit = claim.isInheritParent();
                form.button("Share Members: " + (inherit ? "On" : "Off") + BUTTON_NOTE
                                + (inherit ? "Main claim members can use this" : "Only its own members can use this"),
                        () -> actions.setInherit(user, target, !inherit, () -> this.sync(player, reopen)));
            }
            if (actions.canDelete(user, claim)) {
                form.button(DANGER + (claim.isChildClaim() ? "Delete Subclaim" : "Delete Claim"),
                        () -> this.confirmDelete(player, target, claim, reopen));
            }
            form.back(back).send();
        });
    }

    @NotNull
    private String details(@NotNull ClaimTarget target, @NotNull Claim claim) {
        return String.join("\n",
                line("Location", ClaimText.location(target.world(), claim)),
                line("Size", ClaimText.size(claim)),
                line("Created", ClaimText.created(claim))
        );
    }

    @NotNull
    private static String line(@NotNull String label, @NotNull String value) {
        return LABEL + label + ": " + VALUE + value;
    }

    private void confirmDelete(@NotNull Player player, @NotNull ClaimTarget target, @NotNull Claim claim, @NotNull Runnable back) {
        final int subclaims = claim.getChildren().size();
        this.confirm(player, claim.isChildClaim() ? "Delete Subclaim" : "Delete Claim", this.details(target, claim) + "\n\n" + ERROR
                        + (subclaims == 0 ? "The land will no longer be protected."
                        : "The land and its %d subclaims will no longer be protected.".formatted(subclaims)),
                "Delete it", () -> actions.delete(plugin.getOnlineUser(player), target), back);
    }

    public void members(@NotNull Player player, @NotNull ClaimTarget target, @Nullable Runnable back) {
        final OnlineUser user = plugin.getOnlineUser(player);
        actions.find(user, target).ifPresent(view -> {
            final List<ClaimMember> members = actions.members(view.world(), view.claim());
            final Runnable reopen = () -> this.members(player, target, back);
            final ButtonForm form = new ButtonForm(player, "Claim Members", LABEL + (members.isEmpty()
                    ? "You haven't trusted anyone here yet." : "Pick a member to change what they can do."));
            if (!actions.grantableLevels(user, view.claim()).isEmpty()) {
                form.button("Add Member", () -> this.addMember(player, target, null, reopen));
            }
            members.forEach(member -> form.button(member.name() + BUTTON_NOTE + member.access(),
                    () -> this.member(player, target, member.trustable(), reopen)));
            form.back(back).send();
        });
    }

    private void member(@NotNull Player player, @NotNull ClaimTarget target, @NotNull Trustable trustable, @NotNull Runnable back) {
        final OnlineUser user = plugin.getOnlineUser(player);
        actions.find(user, target).ifPresent(view -> {
            final TrustLevel current = actions.level(view.claim(), trustable).orElse(null);
            final ClaimMember member = ClaimMember.of(trustable, current, plugin);
            final List<TrustCommand> levels = actions.grantableLevels(user, view.claim());
            final ButtonForm form = new ButtonForm(player, member.name(),
                    line("Access", member.access()) + "\n\n" + this.describe(levels));
            for (TrustCommand level : levels) {
                final boolean selected = level.getLevel().getId().equals(current == null ? null : current.getId());
                form.button(level.getLevel().getDisplayName() + (selected ? "\n§2Selected" : ""), selected
                        ? back : () -> actions.trust(user, target, trustable, level, () -> this.sync(player, back)));
            }
            if (current != null && actions.canUse(UnTrustCommand.class, user, view.claim())) {
                form.button(DANGER + "Remove from claim",
                        () -> actions.untrust(user, target, trustable, () -> this.sync(player, back)));
            }
            form.back(back).send();
        });
    }

    @NotNull
    private String describe(@NotNull List<TrustCommand> levels) {
        return String.join("\n", levels.stream()
                .map(TrustCommand::getLevel)
                .map(level -> VALUE + level.getDisplayName() + LABEL + ": " + level.getDescription()).toList());
    }

    private void addMember(@NotNull Player player, @NotNull ClaimTarget target, @Nullable String error, @NotNull Runnable back) {
        final OnlineUser user = plugin.getOnlineUser(player);
        actions.find(user, target).ifPresent(view -> {
            final List<TrustCommand> levels = actions.grantableLevels(user, view.claim());
            if (levels.isEmpty()) {
                back.run();
                return;
            }
            final int preferred = plugin.getBuildTrustLevel()
                    .map(build -> levels.stream().map(TrustCommand::getLevel).toList().indexOf(build)).orElse(0);
            this.pick(player, target, "Add Member", this.describe(levels), error, actions.trustCandidates(user, view.claim()),
                    levels.stream().map(level -> level.getLevel().getDisplayName()).toList(), Math.max(0, preferred),
                    (picked, level) -> actions.trust(user, target, picked, levels.get(level), () -> this.sync(player, back)),
                    message -> this.addMember(player, target, message, back), back);
        });
    }

    public void bans(@NotNull Player player, @NotNull ClaimTarget target, @Nullable Runnable back) {
        final OnlineUser user = plugin.getOnlineUser(player);
        actions.find(user, target).ifPresent(view -> {
            final List<User> banned = actions.banned(view.world(), view.claim());
            final Runnable reopen = () -> this.bans(player, target, back);
            final ButtonForm form = new ButtonForm(player, "Banned Players", LABEL + (banned.isEmpty()
                    ? "No one is banned from this claim." : "These players can't enter this claim. Pick one to unban them."));
            form.button("Ban Player", () -> this.ban(player, target, null, reopen));
            banned.forEach(entry -> form.button(entry.getName(), () -> this.confirm(
                    player, "Unban Player", VALUE + entry.getName() + LABEL + " will be able to enter this claim again.", "Unban",
                    () -> actions.unban(user, target, entry, () -> this.sync(player, reopen)), reopen
            )));
            form.back(back).send();
        });
    }

    private void ban(@NotNull Player player, @NotNull ClaimTarget target, @Nullable String error, @NotNull Runnable back) {
        final OnlineUser user = plugin.getOnlineUser(player);
        actions.find(user, target).ifPresent(view -> this.pick(
                player, target, "Ban Player", LABEL + "They won't be able to enter this claim.", error,
                actions.banCandidates(user, view.claim()), List.of(), 0,
                (picked, level) -> {
                    if (picked instanceof User banned) {
                        actions.ban(user, target, banned, () -> this.sync(player, back));
                        return;
                    }
                    this.ban(player, target, "You can only ban players.", back);
                },
                message -> this.ban(player, target, message, back), back
        ));
    }

    // The handler reads components by position: details, error, player, typed name, access
    private void pick(@NotNull Player player, @NotNull ClaimTarget target, @NotNull String title, @NotNull String details,
                      @Nullable String error, @NotNull List<Trustable> candidates, @NotNull List<String> levels, int level,
                      @NotNull BiConsumer<Trustable, Integer> onPick, @NotNull Consumer<String> onError, @NotNull Runnable back) {
        final List<String> options = Stream.concat(Stream.of(NO_PLAYER_OPTION), candidates.stream()
                .map(candidate -> candidate.getTrustIdentifier(plugin))).toList();
        final CustomForm.Builder builder = CustomForm.builder().title(title)
                .label(details)
                .label(error == null ? "" : ERROR + error)
                .dropdown("Player", options)
                .input("Or type a name", "Player name", "");
        if (!levels.isEmpty()) {
            builder.dropdown("What can they do?", levels, level);
        }
        this.send(player, builder.validResultHandler(response -> this.sync(player, () -> {
            final String typed = Optional.ofNullable(response.asInput(3)).orElse("").trim();
            final int choice = response.asDropdown(2);
            final int access = levels.isEmpty() ? 0 : response.asDropdown(4);
            if (typed.isEmpty() && choice <= 0) {
                onError.accept("Pick a player or type a name.");
                return;
            }
            if (typed.isEmpty()) {
                onPick.accept(candidates.get(choice - 1), access);
                return;
            }
            actions.lookup(plugin.getOnlineUser(player), target, typed, found -> this.sync(player, () -> found.ifPresentOrElse(
                    picked -> onPick.accept(picked, access),
                    () -> onError.accept("Couldn't find " + typed + ".")
            )));
        })).closedOrInvalidResultHandler(() -> this.sync(player, back)));
    }

    public void flags(@NotNull Player player, @NotNull ClaimTarget target, @Nullable Runnable back) {
        final OnlineUser user = plugin.getOnlineUser(player);
        actions.find(user, target).ifPresent(view -> {
            final Collection<OperationType> allowed = List.copyOf(actions.allowedFlags(view));
            final CustomForm.Builder builder = CustomForm.builder()
                    .title(target.isWilderness() ? "Wilderness Flags" : "Claim Flags");
            final Map<Integer, OperationType> toggles = new LinkedHashMap<>();
            int index = 0;
            for (ClaimFlag.Group group : ClaimFlag.Group.values()) {
                final List<OperationType> types = actions.flags(user).stream()
                        .filter(type -> ClaimFlag.of(type).group() == group).toList();
                if (types.isEmpty()) {
                    continue;
                }
                builder.label(group == ClaimFlag.Group.WORLD ? "§6What can happen here"
                        : target.isWilderness() ? "§6What players can do" : "§6What players you haven't trusted can do");
                index++;
                for (OperationType type : types) {
                    final ClaimFlag flag = ClaimFlag.of(type);
                    builder.toggle(flag.title() + ": " + flag.description(), allowed.contains(type));
                    toggles.put(index++, type);
                }
            }

            this.send(player, builder.validResultHandler(response -> this.sync(player, () -> {
                final Map<OperationType, Boolean> changes = new HashMap<>();
                toggles.forEach((toggle, type) -> {
                    final boolean value = response.asToggle(toggle);
                    if (value != allowed.contains(type)) {
                        changes.put(type, value);
                    }
                });
                if (!changes.isEmpty()) {
                    actions.setFlags(user, target, changes);
                    user.sendMessage(plugin.getLocales().format("[Updated %d flag(s).](#00fb9a)".formatted(changes.size())));
                }
                if (back != null) {
                    back.run();
                }
            })).closedOrInvalidResultHandler(() -> {
                if (back != null) {
                    this.sync(player, back);
                }
            }));
        });
    }

    public void claims(@NotNull Player player, @NotNull User owner) {
        final boolean own = owner.getUuid().equals(player.getUniqueId());
        this.claimList(player, own ? "Your Claims" : owner.getName() + "'s Claims", ListedClaim.ownedBy(owner, plugin),
                null, () -> this.claims(player, owner));
    }

    private void subclaims(@NotNull Player player, @NotNull ClaimTarget target, @NotNull Runnable back) {
        this.claimList(player, "Subclaims", ListedClaim.subclaims(target, plugin), back,
                () -> this.subclaims(player, target, back));
    }

    private void claimList(@NotNull Player player, @NotNull String title, @NotNull List<ListedClaim> claims,
                           @Nullable Runnable back, @NotNull Runnable reopen) {
        final ButtonForm form = new ButtonForm(player, title, LABEL + (claims.isEmpty()
                ? "No claims yet. Type /claim and a radius to protect the land around you." : "Pick a claim to open it."));
        claims.stream()
                .sorted(Comparator.comparingInt((ListedClaim listed) -> listed.claim().getRegion().getSurfaceArea()).reversed())
                .forEach(listed -> form.button(
                        ClaimText.location(listed.target().world(), listed.claim()) + BUTTON_NOTE + ClaimText.size(listed.claim()),
                        () -> this.claim(player, listed.target(), reopen)));
        form.back(back).send();
    }

    private void confirm(@NotNull Player player, @NotNull String title, @NotNull String content, @NotNull String accept,
                         @NotNull Runnable onAccept, @NotNull Runnable onDeny) {
        this.send(player, ModalForm.builder().title(title).content(content)
                .button1(accept).button2("Back")
                .validResultHandler(response -> this.sync(player, response.clickedFirst() ? onAccept : onDeny)));
    }

    private void send(@NotNull Player player, @NotNull FormBuilder<?, ?, ?> form) {
        FloodgateApi.getInstance().sendForm(player.getUniqueId(), form);
    }

    private void sync(@NotNull Player player, @NotNull Runnable runnable) {
        plugin.runSync(player, runnable);
    }

    private final class ButtonForm {

        private final Player player;
        private final SimpleForm.Builder form;
        private final List<Runnable> onClick = new ArrayList<>();

        private ButtonForm(@NotNull Player player, @NotNull String title, @NotNull String content) {
            this.player = player;
            this.form = SimpleForm.builder().title(title).content(content);
        }

        private void button(@NotNull String text, @NotNull Runnable action) {
            form.button(text);
            onClick.add(action);
        }

        @NotNull
        private ButtonForm back(@Nullable Runnable back) {
            this.button(back == null ? "Close" : "Back", back == null ? () -> {} : back);
            return this;
        }

        private void send() {
            ClaimForms.this.send(player, form.validResultHandler(response ->
                    ClaimForms.this.sync(player, onClick.get(response.clickedButtonId()))));
        }
    }

}
