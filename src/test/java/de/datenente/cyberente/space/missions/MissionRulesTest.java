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

import static de.datenente.cyberente.space.missions.TestMissions.finished;
import static de.datenente.cyberente.space.missions.TestMissions.mission;
import static de.datenente.cyberente.space.missions.TestMissions.needs;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class MissionRulesTest {

    private static final UUID PLAYER = new UUID(1, 2);
    private static final LocalDate TODAY = LocalDate.of(2026, 5, 4);
    private static final long NOW = 1_000_000_000L;

    private final Mission cows = mission("cows", MissionType.RESCUE, Requirement.NONE);
    private final Mission probe = mission("probe", MissionType.SALVAGE, Requirement.NONE);
    private final Mission masts = mission("masts", MissionType.SALVAGE, needs(2, Map.of()));
    private final Mission pirates = mission("pirates", MissionType.COMBAT, needs(1, Map.of("cows", 3)));
    private final MissionRules rules = new MissionRules(List.of(this.cows, this.probe, this.masts, this.pirates));

    private Offer.State state(Mission mission, Map<String, MissionProgress> all, DailyMission daily) {
        return this.rules
                .offer(PLAYER, mission, all, daily, NOW, MissionRules.MAX_ACCEPTED)
                .state();
    }

    @Test
    void theLevelsCountAllMissionsOfTheirType() {
        Map<MissionType, MissionLevel> levels =
                this.rules.levels(Map.of("probe", finished(2), "masts", finished(5), "deleted", finished(90)));
        assertEquals(3, levels.get(MissionType.SALVAGE).level());
        assertEquals(7, levels.get(MissionType.SALVAGE).finished());
        assertEquals(1, levels.get(MissionType.COMBAT).level());
        assertEquals(MissionType.values().length, levels.size());
    }

    @Test
    void aLevelOrAnotherMissionUnlocks() {
        Map<String, MissionProgress> start = Map.of("probe", finished(2), "cows", finished(1));
        assertEquals(
                List.of(new Requirement.Missing.Level(MissionType.SALVAGE, 2, 1)),
                this.rules.missing(this.masts, start));
        assertEquals(List.of(new Requirement.Missing.Times(this.cows, 3, 1)), this.rules.missing(this.pirates, start));
        assertEquals(Offer.State.LOCKED, state(this.masts, start, null));

        Map<String, MissionProgress> later = Map.of("probe", finished(3), "cows", finished(3));
        assertEquals(Offer.State.OPEN, state(this.masts, later, null));
        assertEquals(Offer.State.OPEN, state(this.pirates, later, null));
    }

    @Test
    void whatIsAcceptedStaysOpenEvenIfItIsLocked() {
        Map<String, MissionProgress> all = Map.of("masts", new MissionProgress(0, true, 0, 0));
        assertEquals(Offer.State.ACTIVE, state(this.masts, all, null));
    }

    @Test
    void onlyTheFinishedMissionHasABreak() {
        MissionProgress justNow = new MissionProgress(1, false, 0, 0, 0, NOW - 60_000, false, 0, false);
        Map<String, MissionProgress> all = Map.of("cows", justNow);
        Offer offer = this.rules.offer(PLAYER, this.cows, all, null, NOW, MissionRules.MAX_ACCEPTED);
        assertEquals(Offer.State.BREAK, offer.state());
        assertEquals(4 * 60_000, offer.waitMillis());
        assertFalse(offer.isAcceptable());
        assertEquals(Offer.State.OPEN, state(this.probe, all, null));
        assertEquals(
                Offer.State.OPEN,
                this.rules
                        .offer(PLAYER, this.cows, all, null, NOW + 4 * 60_000, MissionRules.MAX_ACCEPTED)
                        .state());
    }

    @Test
    void theDailyMissionNeedsNoBreakButOnlyOnce() {
        Map<String, MissionProgress> all = Map.of("cows", new MissionProgress(1, false, 0, 0, 0, NOW, false, 0, false));
        DailyMission daily = new DailyMission(TODAY, "cows", false);
        assertEquals(Offer.State.DAILY, state(this.cows, all, daily));
        assertEquals(Offer.State.BREAK, state(this.cows, all, daily.asTaken()));
    }

    @Test
    void theDailyMissionDoesNotUnlock() {
        assertEquals(Offer.State.LOCKED, state(this.masts, Map.of(), new DailyMission(TODAY, "masts", false)));
    }

    @Test
    void onlyWhatCanBeAcceptedIsChosenForTheDay() {
        assertEquals(List.of(this.cows, this.probe), this.rules.dailyCandidates(PLAYER, Leader.LUNA, Map.of()));
        when(this.cows.task().isOpen()).thenReturn(false);
        assertEquals(List.of(this.probe), this.rules.dailyCandidates(PLAYER, Leader.LUNA, Map.of()));
        assertTrue(this.rules.dailyCandidates(PLAYER, Leader.ORION, Map.of()).isEmpty());
    }

    @Test
    void aLeaderOffersTheOwnMissionsThatAreNotAccepted() {
        assertEquals(4, offers(Leader.LUNA, Map.of()).size());
        assertTrue(offers(Leader.ARES, Map.of()).isEmpty());
        Map<String, MissionProgress> active = Map.of("probe", new MissionProgress(0, true, 0, 0));
        assertFalse(offers(Leader.LUNA, active).contains(this.probe));

        when(this.cows.task().isOpen()).thenReturn(false);
        assertFalse(offers(Leader.LUNA, Map.of()).contains(this.cows));
    }

    @Test
    void oneAcceptedMissionIsTracked() {
        assertTrue(MissionRules.tracked(List.of()).isEmpty());
        MissionProgress resting = new MissionProgress(0, true, 1, 0);
        // From before there was a mark: the first one
        assertEquals(this.cows, tracked(Map.of("cows", resting, "probe", resting)));
        assertEquals(this.probe, tracked(Map.of("cows", resting, "probe", resting.withTracked(true))));
        // Only what is accepted
        assertEquals(this.probe, tracked(Map.of("cows", finished(1).withTracked(true), "probe", resting)));
    }

    private Mission tracked(Map<String, MissionProgress> all) {
        return MissionRules.tracked(this.rules.accepted(PLAYER, all))
                .orElseThrow()
                .mission();
    }

    @Test
    void onlySoManyMissionsCanBeAccepted() {
        List<Mission> many = new ArrayList<>();
        Map<String, MissionProgress> all = new HashMap<>();
        for (int number = 0; number <= MissionRules.MAX_ACCEPTED; number++) {
            many.add(mission("m" + number, MissionType.MINING, Requirement.NONE));
        }
        MissionRules full = new MissionRules(many);
        Mission last = many.getLast();
        for (Mission mission : many.subList(1, MissionRules.MAX_ACCEPTED)) {
            all.put(mission.id(), new MissionProgress(0, true, 0, 0));
        }
        assertEquals(
                Offer.State.OPEN,
                full.offer(PLAYER, last, all, null, NOW, MissionRules.MAX_ACCEPTED)
                        .state());
        all.put("m0", new MissionProgress(0, true, 0, 0));
        Offer refused = full.offer(
                PLAYER, last, all, new DailyMission(TODAY, last.id(), false), NOW, MissionRules.MAX_ACCEPTED);
        assertEquals(Offer.State.FULL, refused.state());
        assertFalse(refused.isAcceptable());
    }

    private List<Mission> offers(Leader leader, Map<String, MissionProgress> all) {
        return this.rules.offers(PLAYER, leader, all, null, NOW, MissionRules.MAX_ACCEPTED).stream()
                .map(Offer::mission)
                .toList();
    }

    @Test
    void aFinishedStageCanBringALevelAndUnlock() {
        Map<String, MissionProgress> all = new HashMap<>(Map.of("probe", finished(3), "cows", finished(2)));
        MissionRules.Gain gain = this.rules.gain(this.probe, all);
        assertEquals(MissionLevel.of(3), gain.level());
        assertEquals(List.of(this.masts), gain.unlocked());

        MissionRules.Gain none = this.rules.gain(this.cows, all);
        assertNull(none.level());
        assertTrue(none.unlocked().isEmpty());
        all.put("cows", finished(3));
        assertEquals(List.of(this.pirates), this.rules.gain(this.cows, all).unlocked());
    }

    @Test
    void anAdminUnlocksAMission() {
        assertFalse(this.rules.missing(this.masts, Map.of()).isEmpty());
        Map<String, MissionProgress> all = Map.of("masts", MissionProgress.NONE.withUnlocked(true));
        assertTrue(this.rules.missing(this.masts, all).isEmpty());
    }

    @Test
    void anAdminChangesALevel() {
        String key = MissionRules.bonusKey(MissionType.RESCUE);
        Map<String, MissionProgress> all = new HashMap<>(Map.of("cows", finished(3)));
        assertEquals(2, this.rules.level(MissionType.RESCUE, all).level());
        all.put(key, finished(MissionLevel.stages(5) - 3));
        assertEquals(5, this.rules.level(MissionType.RESCUE, all).level());
        assertEquals(1, this.rules.level(MissionType.SALVAGE, all).level());
        all.put(key, finished(-3));
        assertEquals(1, this.rules.level(MissionType.RESCUE, all).level());
        assertEquals(3, this.rules.finished(MissionType.RESCUE, all));
        all.put("cows", finished(1));
        assertEquals(1, this.rules.level(MissionType.RESCUE, all).level(), "never below the first");
    }

    @Test
    void thereIsOnlyOneMissionWithAnId() {
        assertThrows(IllegalArgumentException.class, () -> this.rules.add(this.cows));
    }
}
