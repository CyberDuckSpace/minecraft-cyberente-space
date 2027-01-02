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
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import org.jspecify.annotations.Nullable;

/** Levels, what is unlocked and what a leader offers, from the saved progress. Without server and database. */
public final class MissionRules {

    /** So many missions can be accepted at a time; only one of them makes progress. */
    static final int MAX_ACCEPTED = 5;

    /** The mission of the party does not count. */
    static final int UNLIMITED = Integer.MAX_VALUE;

    private final List<Mission> missions;

    public MissionRules(List<Mission> missions) {
        this.missions = new CopyOnWriteArrayList<>(missions);
    }

    /** Another one, at the end. */
    void add(Mission mission) {
        if (byId(mission.id()).isPresent()) {
            throw new IllegalArgumentException("there is already a mission \"" + mission.id() + "\"");
        }
        this.missions.add(mission);
    }

    /** All in the order of {@code missions.json}. */
    List<Mission> missions() {
        return Collections.unmodifiableList(this.missions);
    }

    static MissionProgress progress(Map<String, MissionProgress> all, Mission mission) {
        return all.getOrDefault(mission.id(), MissionProgress.NONE);
    }

    // region Levels
    /** The level in each type, in the order of the types. */
    Map<MissionType, MissionLevel> levels(Map<String, MissionProgress> all) {
        Map<MissionType, MissionLevel> levels = new EnumMap<>(MissionType.class);
        for (MissionType type : MissionType.values()) levels.put(type, level(type, all));
        return levels;
    }

    /**
     * The stages an admin has added to a type, or taken away with a number below zero, are saved like those of a mission. No
     * mission can have such an id.
     */
    static String bonusKey(MissionType type) {
        return "level/" + type.id();
    }

    MissionLevel level(MissionType type, Map<String, MissionProgress> all) {
        int bonus = all.getOrDefault(bonusKey(type), MissionProgress.NONE).completed();
        return MissionLevel.of(Math.max(0, finished(type, all) + bonus));
    }

    /** The stages of a type the player has really finished. */
    int finished(MissionType type, Map<String, MissionProgress> all) {
        return this.missions.stream()
                .filter(mission -> mission.type() == type)
                .mapToInt(mission -> progress(all, mission).completed())
                .sum();
    }

    /** What the player still needs for a mission; empty if it is unlocked. */
    List<Requirement.Missing> missing(Mission mission, Map<String, MissionProgress> all) {
        if (progress(all, mission).unlocked()) return List.of();
        List<Requirement.Missing> missing = new ArrayList<>();
        int level = level(mission.type(), all).level();
        if (level < mission.requirement().level()) {
            missing.add(new Requirement.Missing.Level(
                    mission.type(), mission.requirement().level(), level));
        }
        for (Mission other : this.missions) {
            int times = mission.requirement().missions().getOrDefault(other.id(), 0);
            int done = progress(all, other).completed();
            if (done < times) missing.add(new Requirement.Missing.Times(other, times, done));
        }
        return List.copyOf(missing);
    }
    // endregion

    // region Accepted
    /** In the order of {@code missions.json}. */
    List<Assignment> accepted(UUID player, Map<String, MissionProgress> all) {
        return this.missions.stream()
                .map(mission -> Assignment.of(player, mission, progress(all, mission)))
                .filter(assignment -> assignment.progress().active())
                .toList();
    }

    /**
     * The only one that makes progress, the others rest. If none is marked, because it was finished or everything is from
     * before there was a mark, it is the first one.
     */
    static Optional<Assignment> tracked(List<Assignment> accepted) {
        return accepted.stream()
                .filter(assignment -> assignment.progress().tracked())
                .findFirst()
                .or(() -> accepted.stream().findFirst());
    }
    // endregion

    // region Offers
    static boolean isOffered(Mission mission, Leader leader, UUID player) {
        return mission.leaders().contains(leader)
                && mission.task().isOpen()
                && !mission.task().isPointlessFor(player);
    }

    /** What can be the daily mission of a leader today. */
    List<Mission> dailyCandidates(UUID player, Leader leader, Map<String, MissionProgress> all) {
        return this.missions.stream()
                .filter(mission -> isOffered(mission, leader, player))
                .filter(mission -> missing(mission, all).isEmpty())
                .filter(mission -> !progress(all, mission).isFinished(mission))
                // Still open from yesterday
                .filter(mission -> !progress(all, mission).isDaily())
                .toList();
    }

    /**
     * What a leader has besides the accepted missions; what cannot be done at the moment is left out.
     *
     * @param room see {@link #offer}
     */
    List<Offer> offers(
            UUID player,
            Leader leader,
            Map<String, MissionProgress> all,
            @Nullable DailyMission daily,
            long now,
            int room) {
        return this.missions.stream()
                .filter(mission -> isOffered(mission, leader, player))
                .map(mission -> offer(player, mission, all, daily, now, room))
                .filter(offer -> offer.state() != Offer.State.ACTIVE)
                .toList();
    }

    /**
     * How one mission stands for a player.
     *
     * @param room how many the player may have accepted: {@link #MAX_ACCEPTED}, or {@link #UNLIMITED} if it is for the party
     */
    Offer offer(
            UUID player,
            Mission mission,
            Map<String, MissionProgress> all,
            @Nullable DailyMission daily,
            long now,
            int room) {
        MissionProgress progress = progress(all, mission);
        Assignment assignment = Assignment.of(player, mission, progress);
        if (progress.active()) return new Offer(assignment, Offer.State.ACTIVE, List.of(), 0);
        if (progress.isFinished(mission)) return new Offer(assignment, Offer.State.FINISHED, List.of(), 0);
        List<Requirement.Missing> missing = missing(mission, all);
        if (!missing.isEmpty()) return new Offer(assignment, Offer.State.LOCKED, missing, 0);
        boolean isDaily = daily != null && daily.isOpen(mission);
        long wait = progress.waitMillis(now);
        if (!isDaily && wait > 0) return new Offer(assignment, Offer.State.BREAK, List.of(), wait);
        if (accepted(player, all).size() >= room) {
            return new Offer(assignment, Offer.State.FULL, List.of(), 0);
        }
        return new Offer(assignment, isDaily ? Offer.State.DAILY : Offer.State.OPEN, List.of(), 0);
    }
    // endregion

    // region Unlocking
    /**
     * What a finished stage changed.
     *
     * @param level the new level, null if it is still the same
     * @param unlocked missions that can be accepted from now on
     */
    record Gain(@Nullable MissionLevel level, List<Mission> unlocked) {}

    /** @param after the progress with the stage that was finished just now */
    Gain gain(Mission finished, Map<String, MissionProgress> after) {
        Map<String, MissionProgress> before = new HashMap<>(after);
        before.computeIfPresent(
                finished.id(), (id, progress) -> progress.withCompleted(Math.max(0, progress.completed() - 1)));
        MissionLevel level = level(finished.type(), after);
        boolean higher = level.level() > level(finished.type(), before).level();
        List<Mission> unlocked = this.missions.stream()
                .filter(mission -> !missing(mission, before).isEmpty()
                        && missing(mission, after).isEmpty())
                .toList();
        return new Gain(higher ? level : null, unlocked);
    }
    // endregion

    Optional<Mission> byId(String id) {
        return this.missions.stream().filter(mission -> mission.id().equals(id)).findFirst();
    }
}
