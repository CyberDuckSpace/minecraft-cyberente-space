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
package de.datenente.cyberente.space.race.run;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.datenente.cyberente.space.race.run.RaceProgress.Step;
import de.datenente.cyberente.space.race.track.Gate;
import de.datenente.cyberente.space.race.track.Point;
import de.datenente.cyberente.space.race.track.Track;
import de.datenente.cyberente.space.race.track.TrackBlueprint;
import de.datenente.cyberente.space.race.track.TrackPlan;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class RaceProgressTest {

    private static final Track TRACK = TrackBlueprint.create(TrackPlan.USUAL);
    private static final double LENGTH = TRACK.line().length();
    private static final double SPEED = 1;

    private static RaceProgress race(int laps) {
        return new RaceProgress(TRACK, laps, TRACK.grid().getFirst());
    }

    /** Along the middle of the road; the last step wins. */
    private static Map<Step, Integer> drive(RaceProgress progress, double from, double to) {
        Map<Step, Integer> steps = new EnumMap<>(Step.class);
        double speed = from < to ? SPEED : -SPEED;
        for (double place = from; speed > 0 ? place <= to : place >= to; place += speed) {
            Step step = progress.move(TRACK.line().at(place));
            steps.merge(step, 1, Integer::sum);
            if (step == Step.FINISH) break;
        }
        return steps;
    }

    @Test
    void aRaceOfTwoLaps() {
        RaceProgress progress = race(2);
        Map<Step, Integer> steps = drive(progress, -4, 3 * LENGTH);
        assertEquals(1, steps.get(Step.LAP));
        assertEquals(1, steps.get(Step.FINISH));
        assertEquals(2 * TRACK.gates().size() - 1, steps.get(Step.GATE));
        // The first step leads to the start of the drive, so the line is crossed 5 ticks after the start
        assertEquals(5 + 2 * LENGTH / SPEED, progress.ticks(), 0.5);
        assertEquals(LENGTH / SPEED, progress.bestLap(), 0.5);
        assertEquals(2, progress.lap());
    }

    @Test
    void backwardsNothingCounts() {
        RaceProgress progress = race(1);
        Map<Step, Integer> steps = drive(progress, -4, -2 * LENGTH);
        assertEquals(Set.of(Step.NOTHING), steps.keySet());
        assertTrue(progress.isWrongWay());
        assertEquals(TRACK.grid().getFirst(), progress.spot());
    }

    /** To the start line, back over it and forwards again: that is no lap. */
    @Test
    void drivingToAndFroOverTheLineIsNoLap() {
        RaceProgress progress = race(1);
        for (int turn = 0; turn < 5; turn++) {
            drive(progress, -6, 6);
            drive(progress, 6, -6);
        }
        assertEquals(1, progress.lap());
        assertEquals(TRACK.gates().getFirst().spot(), progress.spot());
        assertTrue(progress.score() < 2);
    }

    /** From the start straight over to the other side and to the line again. */
    @Test
    void aShortCutDoesNotCount() {
        RaceProgress progress = race(1);
        drive(progress, -4, 6);
        List<Gate> gates = TRACK.gates();
        Point from = TRACK.line().at(6);
        Point to = TRACK.line().at(gates.get(gates.size() - 1).place() - 5);
        for (int part = 1; part <= 40; part++) {
            progress.move(
                    new Point(from.x() + (to.x() - from.x()) * part / 40, from.z() + (to.z() - from.z()) * part / 40));
        }
        Map<Step, Integer> steps = drive(progress, gates.get(gates.size() - 1).place() - 5, LENGTH + 10);
        assertFalse(steps.containsKey(Step.FINISH));
        assertFalse(steps.containsKey(Step.LAP));
        assertEquals(gates.getFirst().spot(), progress.spot());
    }

    @Test
    void afterAFallItGoesOnAtTheLastGate() {
        RaceProgress progress = race(1);
        double third = TRACK.gates().get(2).place();
        drive(progress, -4, third + 10);
        assertEquals(TRACK.gates().get(2).spot(), progress.spot());
        double score = progress.score();
        progress.put(progress.spot());
        assertTrue(progress.score() < score);
        assertEquals(1, drive(progress, third, LENGTH + 5).get(Step.FINISH));
    }

    @Test
    void whoDoesNotMoveIsNoticed() {
        RaceProgress progress = race(1);
        for (int tick = 0; tick < 100; tick++)
            progress.move(TRACK.grid().getFirst().at());
        for (int tick = 0; tick < 100; tick++) progress.stand();
        assertEquals(200, progress.idleTicks());
        assertFalse(progress.isWrongWay());
    }

    @Test
    void theStandingsFollowTheScoreAndThenTheTime() {
        UUID one = new UUID(0, 1);
        UUID two = new UUID(0, 2);
        UUID three = new UUID(0, 3);
        Standings standings = new Standings(List.of(one, two, three));
        standings.update(one, 3.2);
        standings.update(two, 3.5);
        assertEquals(2, standings.place(one));
        assertEquals(1, standings.place(two));
        standings.finish(one, 200.7);
        // Told later, but it was faster within the same tick
        standings.finish(two, 200.4);
        standings.finish(two, 100);
        assertEquals(1, standings.place(two));
        assertEquals(2, standings.place(one));
        assertEquals(3, standings.place(three));
        standings.remove(three);
        standings.finish(three, 10);
        assertTrue(standings.isOver());
        assertEquals(2, standings.count());
    }

    @Test
    void timesAreEasyToRead() {
        assertEquals("0:09,05", RaceClock.show(9_059));
        assertEquals("2:03,40", RaceClock.show(123_400));
        assertEquals(1_010, RaceClock.millis(20.2));
    }
}
