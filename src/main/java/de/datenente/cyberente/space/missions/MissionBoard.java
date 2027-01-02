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

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.jspecify.annotations.Nullable;

/**
 * What the players on this server are working on, without asking the database each time: for the sidebar and for what
 * happens around them. From any thread.
 */
public final class MissionBoard implements Listener {

    /**
     * The tracked mission for the sidebar.
     *
     * @param goal how much the stage needs
     * @param target null if it can be done anywhere, or if nothing is left there
     * @param delivery where to bring it, null as long as there is nothing to bring, see {@link Trip}
     * @param timeLeft minutes and seconds, null without a limit
     */
    public record Active(
            String name,
            int delivered,
            int goal,
            @Nullable Way target,
            @Nullable Way delivery,
            @Nullable String timeLeft) {}

    /**
     * @param changes counted, so an answer that is older than the last change is dropped
     * @param complete whether the database has answered at least once
     */
    private record Known(Map<String, MissionProgress> missions, int changes, boolean complete) {

        static final Known NOTHING = new Known(Map.of(), 0, false);

        Known with(String mission, MissionProgress progress) {
            Map<String, MissionProgress> all = new HashMap<>(this.missions);
            all.put(mission, progress);
            return new Known(Map.copyOf(all), this.changes + 1, this.complete);
        }
    }

    private final MissionDatabase database;
    private final MissionRules rules;
    private final PartyRuns parties;
    private final BooleanSupplier enabled;
    private final MissionTimers timers = new MissionTimers();

    /** Only players who are online. */
    private final Map<UUID, Known> known = new ConcurrentHashMap<>();
    /** One question per player at a time: a slow database must not pile them up. */
    private final Set<UUID> asking = ConcurrentHashMap.newKeySet();

    private final List<Consumer<UUID>> listeners = new CopyOnWriteArrayList<>();

    public MissionBoard(MissionDatabase database, MissionRules rules, PartyRuns parties, BooleanSupplier enabled) {
        this.database = database;
        this.rules = rules;
        this.parties = parties;
        this.enabled = enabled;
        parties.onPlayerChange(this::tell);
    }

    // region Reading
    boolean isEnabled() {
        return this.enabled.getAsBoolean();
    }

    /**
     * The accepted missions in the order of {@code missions.json}, behind the one of the party; none while missions are off
     * or not known yet.
     */
    public List<Assignment> accepted(UUID player) {
        if (!isEnabled()) return List.of();
        List<Assignment> all = new ArrayList<>(this.rules.accepted(player, progress(player)));
        this.parties.assignment(player).ifPresent(all::addFirst);
        return List.copyOf(all);
    }

    /** The one the player works on, that of the party if it has one: only this one makes progress and has something in the world. */
    public Optional<Assignment> tracked(UUID player) {
        return MissionRules.tracked(accepted(player));
    }

    /** The same if it is this mission. */
    public Optional<Assignment> tracked(UUID player, Mission mission) {
        return tracked(player).filter(assignment -> assignment.mission().equals(mission));
    }

    /**
     * Everybody on this server who works on a stage right now. Nobody else does for a mission of their own.
     *
     * @param first comes first if they are one of them
     * @param stage see {@link Assignment#stageId}
     */
    public List<UUID> workers(UUID first, String stage) {
        return Stream.concat(Stream.of(first), this.parties.workers(stage).stream())
                .distinct()
                .filter(this.known::containsKey)
                .filter(player -> tracked(player)
                        .filter(assignment -> assignment.stageId().equals(stage))
                        .isPresent())
                .toList();
    }

    /** For the sidebar of a player. On their thread. */
    public List<Active> shown(Player player) {
        World here = player.getWorld();
        return tracked(player.getUniqueId()).stream()
                .map(assignment -> {
                    Trip trip = assignment.trip(player);
                    Way target = assignment.target(here).orElse(null);
                    Way delivery = assignment.delivery(here);
                    return new Active(
                            assignment.mission().name(),
                            assignment.progress().delivered(),
                            assignment.progress().stage(assignment.mission()).goal(),
                            trip.target(target, delivery),
                            trip.delivery(target, delivery),
                            timeLeft(assignment));
                })
                .toList();
    }

    /**
     * The ids of everything the player has accepted, also of what rests, see {@link Assignment#stageId} and {@link Assignment#stepId}; empty while it
     * is not known.
     */
    public Optional<Set<String>> runs(UUID player) {
        boolean isKnown = this.parties.isKnown()
                && this.known.getOrDefault(player, Known.NOTHING).complete();
        if (!isEnabled() || !isKnown) return Optional.empty();
        return Optional.of(accepted(player).stream()
                .flatMap(assignment -> Stream.of(assignment.stageId(), assignment.stepId()))
                .collect(Collectors.toUnmodifiableSet()));
    }

    /** Everything that is known about the own missions of a player, by the id of the mission. */
    public Map<String, MissionProgress> progress(UUID player) {
        return this.known.getOrDefault(player, Known.NOTHING).missions();
    }

    private @Nullable String timeLeft(Assignment assignment) {
        OptionalLong left = this.timers.left(assignment);
        return left.isPresent() ? MissionTexts.duration(left.getAsLong()) : null;
    }

    /** How long they still have for missions with a time limit. */
    MissionTimers timers() {
        return this.timers;
    }
    // endregion

    // region Keeping up
    /** {@code listener} hears from any thread whose missions have changed. */
    public void onChange(Consumer<UUID> listener) {
        this.listeners.add(listener);
    }

    private void change(UUID player, UnaryOperator<Known> change) {
        Known before = this.known.get(player);
        Known after = this.known.computeIfPresent(player, (id, now) -> change.apply(now));
        if (before == null || after == null) return;
        if (before.complete() != after.complete() || !before.missions().equals(after.missions())) {
            tell(player);
        }
    }

    private void tell(UUID player) {
        this.listeners.forEach(listener -> listener.accept(player));
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        arrive(event.getPlayer());
    }

    /** Somebody is there, or missions were switched on. */
    public void arrive(Player player) {
        this.known.putIfAbsent(player.getUniqueId(), Known.NOTHING);
        read(player.getUniqueId());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        this.known.remove(event.getPlayer().getUniqueId());
    }

    /** The player did something. */
    void update(UUID player, Mission mission, MissionProgress progress) {
        change(player, before -> before.with(mission.id(), progress));
    }

    /** What the database said just now, while no step of the player was running. */
    void learn(UUID player, Map<String, MissionProgress> all) {
        change(player, before -> new Known(Map.copyOf(all), before.changes() + 1, true));
    }

    /** Reads these players again: somebody can change the database. Who cannot be read keeps what was known. */
    public void refresh(Collection<UUID> players) {
        players.forEach(this::read);
    }

    /** Reads one player again. */
    public void read(UUID player) {
        Known before = this.known.get(player);
        if (before == null
                || !this.enabled.getAsBoolean()
                || this.rules.missions().isEmpty()
                || !this.asking.add(player)) {
            return;
        }
        this.database.load(player).whenComplete((all, error) -> {
            this.asking.remove(player);
            if (error != null) return;
            change(
                    player,
                    now -> now.changes() == before.changes() ? new Known(Map.copyOf(all), now.changes(), true) : now);
        });
    }
    // endregion
}
