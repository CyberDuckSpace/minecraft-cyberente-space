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
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** Levels, what is unlocked and what a leader offers, from the saved progress. Without server and database. */
public final class MissionRules {

    private final List<Mission> missions;

    public MissionRules(List<Mission> missions) {
        this.missions = missions;
    }

    /** All in the order of {@code missions.json}. */
    List<Mission> missions() {
        return this.missions;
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

    MissionLevel level(MissionType type, Map<String, MissionProgress> all) {
        return MissionLevel.of(this.missions.stream()
                .filter(mission -> mission.type() == type)
                .mapToInt(mission -> progress(all, mission).completed())
                .sum());
    }

    /** What the player still needs for a mission; empty if it is unlocked. */
    List<Requirement.Missing> missing(Mission mission, Map<String, MissionProgress> all) {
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

    // region Offers
    /** What can be the daily mission of a leader today. */
    List<Mission> dailyCandidates(Leader leader, Map<String, MissionProgress> all) {
        return this.missions.stream()
                .filter(mission -> mission.leaders().contains(leader))
                .filter(mission -> mission.task().isOpen())
                .filter(mission -> missing(mission, all).isEmpty())
                .filter(mission -> !progress(all, mission).isFinished(mission))
                // Still open from yesterday
                .filter(mission -> !progress(all, mission).isDaily())
                .toList();
    }

    /** The missions of a leader and those that lead to them; what cannot be done at the moment is left out. */
    List<Offer> offers(
            UUID player, Leader leader, Map<String, MissionProgress> all, @Nullable DailyMission daily, long now) {
        List<Offer> offers = new ArrayList<>();
        for (Mission mission : this.missions) {
            Assignment assignment = Assignment.of(player, mission, progress(all, mission));
            boolean shown = assignment.progress().active()
                    ? mission.leaders().contains(leader) || assignment.leadsTo(leader)
                    : mission.leaders().contains(leader) && mission.task().isOpen();
            if (shown) offers.add(offer(player, mission, all, daily, now));
        }
        return offers;
    }

    /** How one mission stands for a player. */
    Offer offer(
            UUID player, Mission mission, Map<String, MissionProgress> all, @Nullable DailyMission daily, long now) {
        MissionProgress progress = progress(all, mission);
        Assignment assignment = Assignment.of(player, mission, progress);
        if (progress.active()) return new Offer(assignment, Offer.State.ACTIVE, List.of(), 0);
        if (progress.isFinished(mission)) return new Offer(assignment, Offer.State.FINISHED, List.of(), 0);
        List<Requirement.Missing> missing = missing(mission, all);
        if (!missing.isEmpty()) return new Offer(assignment, Offer.State.LOCKED, missing, 0);
        if (daily != null && daily.isOpen(mission)) return new Offer(assignment, Offer.State.DAILY, List.of(), 0);
        long wait = progress.waitMillis(now);
        return new Offer(assignment, wait > 0 ? Offer.State.BREAK : Offer.State.OPEN, List.of(), wait);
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
                finished.id(),
                (id, progress) ->
                        new MissionProgress(Math.max(0, progress.completed() - 1), false, 0, progress.rewardDue()));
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
