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

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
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

    /** More would push everything else out of the sidebar. */
    private static final int MAX_SHOWN = 3;

    /**
     * An accepted mission for the sidebar.
     *
     * @param goal how much the stage needs
     * @param target null if it can be done anywhere
     * @param delivery where to bring it
     */
    public record Active(
            String name, int delivered, int goal, @Nullable Way target, Way delivery) {}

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
    private final List<Mission> missions;
    private final BooleanSupplier enabled;

    /** Only players who are online. */
    private final Map<UUID, Known> known = new ConcurrentHashMap<>();
    /** One question per player at a time: a slow database must not pile them up. */
    private final Set<UUID> asking = ConcurrentHashMap.newKeySet();

    private final List<Consumer<UUID>> listeners = new CopyOnWriteArrayList<>();

    public MissionBoard(MissionDatabase database, List<Mission> missions, BooleanSupplier enabled) {
        this.database = database;
        this.missions = missions;
        this.enabled = enabled;
    }

    // region Reading
    boolean isEnabled() {
        return this.enabled.getAsBoolean();
    }

    /** The accepted missions in the order of {@code missions.json}; none while missions are off or not known yet. */
    public List<Assignment> assignments(UUID player) {
        if (!this.enabled.getAsBoolean()) return List.of();
        Map<String, MissionProgress> all = progress(player);
        return this.missions.stream()
                .map(mission -> Assignment.of(player, mission, all.getOrDefault(mission.id(), MissionProgress.NONE)))
                .filter(assignment -> assignment.progress().active())
                .toList();
    }

    public Optional<Assignment> assignment(UUID player, Mission mission) {
        return assignments(player).stream()
                .filter(assignment -> assignment.mission().equals(mission))
                .findFirst();
    }

    /** For the sidebar of a player in this world. */
    public List<Active> shown(UUID player, World here) {
        return assignments(player).stream()
                .limit(MAX_SHOWN)
                .map(assignment -> new Active(
                        assignment.mission().name(),
                        assignment.progress().delivered(),
                        assignment.progress().stage(assignment.mission()).goal(),
                        assignment.target(here).orElse(null),
                        assignment.delivery(here)))
                .toList();
    }

    /**
     * The ids of everything the player works on, see {@link Assignment#stageId} and {@link Assignment#stepId}; empty while it
     * is not known.
     */
    public Optional<Set<String>> runs(UUID player) {
        if (!isEnabled() || !this.known.getOrDefault(player, Known.NOTHING).complete()) return Optional.empty();
        return Optional.of(assignments(player).stream()
                .flatMap(assignment -> Stream.of(assignment.stageId(), assignment.stepId()))
                .collect(Collectors.toUnmodifiableSet()));
    }

    /** Everything that is known about a player, by the id of the mission. */
    Map<String, MissionProgress> progress(UUID player) {
        return this.known.getOrDefault(player, Known.NOTHING).missions();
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
            this.listeners.forEach(listener -> listener.accept(player));
        }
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
        if (before == null || !this.enabled.getAsBoolean() || this.missions.isEmpty() || !this.asking.add(player)) {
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
