/*
 * MIT License
 *
 * Copyright (c) 2025 - 2026 KeksGauner, CyberEnte
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package de.datenente.cyberente.space.missions;

import de.datenente.cyberente.party.Parties;
import de.datenente.cyberente.party.Party;
import de.datenente.cyberente.party.PartyMember;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;

/**
 * The missions of all parties, in memory and in the {@link PartyDatabase}. Who takes part follows from the party at every
 * moment: whoever leaves it does not have the mission any more. While parties are switched off nobody has one. From any
 * thread.
 */
public final class PartyRuns {

    /** Hears about each step of a run once, also about those made on another server. */
    interface Listener {

        /**
         * @param before null if the party had no run
         * @param informed a player who knows it already, null for nobody
         */
        void changed(Party party, @Nullable PartyRun before, PartyRun after, @Nullable UUID informed);
    }

    private final PartyDatabase database;
    private final MissionRules rules;
    private final Supplier<Optional<Parties>> parties;

    /** By party, the last run of each: also one that is over. */
    private final Map<UUID, PartyRun> runs = new ConcurrentHashMap<>();

    private final List<Listener> listeners = new CopyOnWriteArrayList<>();
    private final List<Consumer<UUID>> playerListeners = new CopyOnWriteArrayList<>();
    private volatile boolean loaded;

    /** @param parties empty while they are switched off */
    public PartyRuns(PartyDatabase database, MissionRules rules, Supplier<Optional<Parties>> parties) {
        this.database = database;
        this.rules = rules;
        this.parties = parties;
    }

    // region Reading
    /** Whether it is known who has a mission with a party. */
    boolean isKnown() {
        return this.loaded || this.parties.get().isEmpty();
    }

    /** False while parties are switched off in Core. */
    boolean areOn() {
        return this.parties.get().isPresent();
    }

    Optional<Party> partyOf(UUID player) {
        return this.parties.get().flatMap(found -> found.of(player));
    }

    /** The mission the party of the player works on, also if the player has finished it already. */
    Optional<PartyRun> runOf(UUID player) {
        return partyOf(player).flatMap(party -> runOf(party));
    }

    Optional<PartyRun> runOf(Party party) {
        return Optional.ofNullable(this.runs.get(party.id())).filter(PartyRun::active);
    }

    /** What the player has to do with the party. */
    Optional<Assignment> assignment(UUID player) {
        return runOf(player).flatMap(run -> assignment(run, player));
    }

    Optional<Assignment> assignment(PartyRun run, UUID player) {
        return this.rules.byId(run.mission()).flatMap(mission -> run.assignment(player, mission));
    }

    /** The party for which this player accepts missions; empty if it is for the player alone. */
    Optional<Party> acceptingFor(UUID player) {
        return partyOf(player)
                .filter(party -> party.members().size() > 1 || runOf(party).isPresent());
    }

    /** Everybody who works on this stage right now, wherever they are. */
    List<UUID> workers(String stage) {
        return this.runs.values().stream()
                .filter(PartyRun::active)
                .flatMap(run -> this.parties.get().flatMap(found -> found.find(run.party())).stream()
                        .flatMap(party -> party.members().stream())
                        .map(PartyMember::id)
                        .filter(player -> assignment(run, player)
                                .filter(assignment -> assignment.stageId().equals(stage))
                                .isPresent()))
                .toList();
    }
    // endregion

    // region Keeping up
    void onChange(Listener listener) {
        this.listeners.add(listener);
    }

    /** {@code listener} hears whose missions have changed. */
    void onPlayerChange(Consumer<UUID> listener) {
        this.playerListeners.add(listener);
    }

    /** This player came into a party or left it. */
    void changed(UUID player) {
        this.playerListeners.forEach(listener -> listener.accept(player));
    }

    /** An answer that is older than what is known is dropped. */
    private void learn(PartyRun run, @Nullable UUID informed) {
        PartyRun[] before = new PartyRun[1];
        PartyRun after = this.runs.compute(run.party(), (id, known) -> {
            before[0] = known;
            return known == null || run.version() > known.version() ? run : known;
        });
        if (after != run) return;
        this.parties.get().flatMap(found -> found.find(run.party())).ifPresent(party -> {
            party.members().forEach(member -> changed(member.id()));
            this.listeners.forEach(listener -> listener.changed(party, before[0], run, informed));
        });
    }

    /**
     * Reads everything again: another server can have changed it, and what happened to the parties while this one was off is
     * made up for. The first time nobody is told anything.
     */
    CompletableFuture<Void> refresh(Parties found) {
        Map<UUID, PartyRun> known = Map.copyOf(this.runs);
        Set<UUID> open = known.values().stream()
                .filter(PartyRun::active)
                .map(PartyRun::party)
                .collect(Collectors.toSet());
        return this.database.load(open).thenAccept(all -> {
            boolean isFirst = !this.loaded;
            if (isFirst) all.forEach(run -> this.runs.putIfAbsent(run.party(), run));
            else all.forEach(run -> learn(run, null));
            this.loaded = true;
            if (isFirst) everybody(found, all).forEach(this::changed);

            Set<UUID> present = all.stream().map(PartyRun::party).collect(Collectors.toSet());
            known.forEach((party, run) -> {
                if (!present.contains(party)) this.runs.remove(party, run);
            });
            all.stream()
                    .filter(PartyRun::active)
                    .forEach(run -> found.find(run.party())
                            .ifPresentOrElse(
                                    party -> {
                                        if (PartyDatabase.isUnsettled(run, party)) settle(party);
                                    },
                                    () -> dissolve(run.party())));
        });
    }

    private static Set<UUID> everybody(Parties found, List<PartyRun> runs) {
        Set<UUID> players = new HashSet<>();
        runs.stream()
                .map(run -> found.find(run.party()))
                .flatMap(Optional::stream)
                .forEach(party -> party.members().forEach(member -> players.add(member.id())));
        return players;
    }
    // endregion

    // region Changing
    CompletableFuture<PartyDatabase.Acceptance> accept(
            Party party,
            UUID player,
            Mission mission,
            Leader leader,
            PartyMode mode,
            @Nullable String expected,
            String base) {
        return learning(
                this.database.accept(party, player, mission, leader, mode, expected, base),
                PartyDatabase.Acceptance::run,
                null);
    }

    /** The player has the mission already, only the others are told. See {@link PartyDatabase#share}. */
    CompletableFuture<PartyDatabase.Sharing> share(
            Party party, Assignment own, PartyMode mode, long used, @Nullable String expected) {
        return learning(
                this.database.share(party, own, mode, used, expected), PartyDatabase.Sharing::run, own.player());
    }

    /**
     * Counts what a player has done for their party.
     *
     * @param isExact see {@link PartyDatabase#advance}
     * @param handIn the same
     * @param base the same
     * @param informed see {@link Listener}
     */
    CompletableFuture<PartyDatabase.Advance> advance(
            Assignment shown,
            int amount,
            boolean isExact,
            @Nullable String handIn,
            @Nullable String base,
            @Nullable UUID informed) {
        Party party = partyOf(shown.player()).orElse(null);
        if (party == null) {
            return CompletableFuture.completedFuture(new PartyDatabase.Advance(null, false, List.of()));
        }
        return learning(
                this.database.advance(party, shown, amount, isExact, handIn, base),
                PartyDatabase.Advance::run,
                informed);
    }

    /** The answer is false if it was over already. */
    CompletableFuture<Boolean> cancel(Party party, Assignment shown) {
        return learning(this.database.cancel(party.id(), shown), run -> run.orElse(null), null)
                .thenApply(Optional::isPresent);
    }

    /** The answer is false if it was over already, or the player is in no party any more. */
    CompletableFuture<Boolean> fail(Assignment shown, FailReason reason) {
        Party party = partyOf(shown.player()).orElse(null);
        if (party == null) return CompletableFuture.completedFuture(false);
        return learning(this.database.fail(party, shown, reason), run -> run.orElse(null), null)
                .thenApply(Optional::isPresent);
    }

    /** Saves how much of the time limit is used. */
    CompletableFuture<Void> use(Assignment shown, long millis) {
        Party party = partyOf(shown.player()).orElse(null);
        if (party == null) return CompletableFuture.completedFuture(null);
        return learning(this.database.use(party.id(), shown, millis), run -> run.orElse(null), null)
                .thenAccept(run -> {});
    }

    /** Somebody has left. */
    CompletableFuture<Void> settle(Party rest) {
        return learning(this.database.settle(rest), run -> run.orElse(null), null)
                .thenAccept(run -> {});
    }

    CompletableFuture<Void> dissolve(UUID party) {
        this.runs.remove(party);
        return this.database.dissolve(party);
    }

    CompletableFuture<Boolean> hasRewards(UUID player) {
        return this.database.hasRewards(player);
    }

    CompletableFuture<PartyDatabase.Claim> claimRewards(UUID player) {
        return this.database.claimRewards(player);
    }

    private <T> CompletableFuture<T> learning(
            CompletableFuture<T> answer, Function<T, @Nullable PartyRun> run, @Nullable UUID informed) {
        return answer.thenApply(found -> {
            Optional.ofNullable(run.apply(found)).ifPresent(now -> learn(now, informed));
            return found;
        });
    }
    // endregion
}
