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
package de.datenente.cyberente.space.race.track;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.datenente.cyberente.space.moon.station.BlockPos;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.IntStream;
import java.util.stream.LongStream;
import java.util.stream.Stream;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;

class TrackBlueprintTest {

    /** The fastest car: 100 km/h, 5 degrees a tick. */
    private static final double SPEED = 100 / 3.6 / 20;

    private static final double TURN = Math.toRadians(5);

    /** Half as wide as the widest car. */
    private static final double CAR = 1.25;

    /** Every ready-made course, and own ones of all lengths and variants; the themes take turns. */
    static Stream<TrackPlan> plans() {
        List<TrackPlan> plans = new ArrayList<>();
        TrackTheme[] themes = TrackTheme.values();
        for (TrackLength length : TrackLength.values()) {
            plans.add(new TrackPlan(length, themes[length.ordinal()], false, TrackVariant.LEVEL, 0));
            for (TrackVariant variant : TrackVariant.values()) {
                LongStream.range(0, 3)
                        .mapToObj(seed -> new TrackPlan(
                                length, themes[(int) (seed + variant.ordinal()) % 4], true, variant, seed))
                        .forEach(plans::add);
            }
        }
        return plans.stream();
    }

    @ParameterizedTest
    @MethodSource("plans")
    void theLapIsClosedAndNeverComesCloseToItself(TrackPlan plan) {
        Centerline line = plan.line();
        for (double place = 0; place < line.length(); place += 0.5) {
            assertEquals(0.5, line.at(place).distance(line.at(place + 0.5)), 0.02, "a jump at " + place);
            double turn = Math.abs(Centerline.wrap(line.headingAt(place + 0.5) - line.headingAt(place)));
            assertTrue(turn <= 0.5 / OwnCourse.MIN_RADIUS + 1e-6, "too tight at " + place);
        }
        assertTrue(line.gap() >= OwnCourse.MIN_GAP, "only " + line.gap() + " blocks between two parts");
        assertTrue(line.extent() <= OwnCourse.MAX_EXTENT);
        assertEquals(1, line.length() / plan.length().blocks(), OwnCourse.TOLERANCE);
    }

    /** Whoever steers to the middle of the road ahead stays on it with full speed, for a whole lap. */
    @ParameterizedTest
    @MethodSource("plans")
    void theFastestCarStaysOnTheRoad(TrackPlan plan) {
        Track track = TrackBlueprint.create(plan);
        Centerline line = track.line();
        Point car = track.grid().getLast().at();
        double heading = track.grid().getLast().heading();
        double place = line.nearest(car, line.length() - StartGrid.LENGTH);
        for (int tick = 0; tick < line.length() / SPEED * 1.2; tick++) {
            double wanted = car.headingTo(line.at(place + 8));
            heading += Math.clamp(Centerline.wrap(wanted - heading), -TURN, TURN);
            car = car.ahead(heading, SPEED, 0);
            place = line.nearest(car, place);
            double off = car.distance(line.at(place));
            assertTrue(off + CAR <= track.halfWidth() + 0.5, "off the road at " + place + ": " + off);
        }
    }

    @ParameterizedTest
    @MethodSource("plans")
    void theGatesComeInOrder(TrackPlan plan) {
        Track track = TrackBlueprint.create(plan);
        List<Gate> gates = track.gates();
        assertTrue(gates.size() >= 5);
        List<Integer> passed = new ArrayList<>();
        Centerline line = track.line();
        for (double place = -1; place < line.length() - 1.5; place += 0.5) {
            Point from = line.at(place);
            Point to = line.at(place + 0.5);
            for (int gate = 0; gate < gates.size(); gate++) {
                Gate.Crossing crossing = gates.get(gate).crossing(from, to);
                if (crossing == null) continue;
                assertTrue(crossing.isForward());
                passed.add(gate);
            }
        }
        assertEquals(IntStream.range(0, gates.size()).boxed().toList(), passed);
    }

    @ParameterizedTest
    @MethodSource("plans")
    void eightCarsStandOnTheRoadBehindTheLine(TrackPlan plan) {
        Track track = TrackBlueprint.create(plan);
        assertEquals(StartGrid.PLACES, track.grid().size());
        for (Spot spot : track.grid()) {
            for (double along = -2; along <= 2; along += 0.5) {
                for (double side = -1; side <= 1; side += 0.5) {
                    Point at = spot.at().ahead(spot.heading(), along, side);
                    assertEquals(spot.y(), top(track, at), "no even road below the car");
                }
            }
            long tooClose = track.grid().stream()
                    .filter(other -> other != spot && other.at().distance(spot.at()) < 3)
                    .count();
            assertEquals(0, tooClose);
        }
    }

    /** Whoever drives anywhere without climbing more than a block reaches the whole road, and never its outside. */
    @ParameterizedTest
    @MethodSource("plans")
    void nobodyGetsOverTheKerb(TrackPlan plan) {
        Track track = TrackBlueprint.create(plan);
        // Asked for every block, so it is only worked out once
        List<Point> line = IntStream.range(0, (int) track.line().length())
                .mapToObj(place -> track.line().at(place))
                .toList();
        Point start = track.grid().getFirst().at();
        BlockPos first = new BlockPos((int) Math.floor(start.x()), 0, (int) Math.floor(start.z()));
        Set<BlockPos> reached = new HashSet<>(Set.of(first));
        Deque<BlockPos> open = new ArrayDeque<>(reached);
        while (!open.isEmpty()) {
            BlockPos at = open.poll();
            double height = top(track, center(at));
            assertTrue(height <= 9, "climbed something at " + at);
            for (BlockPos side : List.of(
                    new BlockPos(1, 0, 0), new BlockPos(-1, 0, 0), new BlockPos(0, 0, 1), new BlockPos(0, 0, -1))) {
                BlockPos next = at.plus(side);
                double there = top(track, center(next));
                if (there - height > 1 || !reached.add(next)) continue;
                assertTrue(isOnRoad(track, line, next), "left the road at " + next + " of " + plan);
                open.add(next);
            }
        }
        for (double place = 0; place < track.line().length(); place++) {
            Point middle = track.line().at(place);
            BlockPos at = new BlockPos((int) Math.floor(middle.x()), 0, (int) Math.floor(middle.z()));
            assertTrue(reached.contains(at), "the road is blocked at " + place);
        }
    }

    private static Point center(BlockPos at) {
        return new Point(at.x() + 0.5, at.z() + 0.5);
    }

    private static boolean isOnRoad(Track track, List<Point> line, BlockPos at) {
        Point center = center(at);
        double closest =
                line.stream().mapToDouble(place -> place.distance(center)).min().orElseThrow();
        return closest <= track.halfWidth() + 0.5;
    }

    /** The surface below the arch, -1 without any block. */
    private static double top(Track track, Point point) {
        int x = (int) Math.floor(point.x());
        int z = (int) Math.floor(point.z());
        double top = -1;
        for (int y = -1; y < 12; y++) {
            String block = track.blocks().get(new BlockPos(x, y, z));
            if (block == null) {
                if (top >= 0) return top;
                continue;
            }
            top = block.contains("slab") ? y + 0.5 : y + 1;
        }
        return top;
    }

    @ParameterizedTest
    @EnumSource(TrackTheme.class)
    void everyBlockExists(TrackTheme theme) {
        Track track = TrackBlueprint.create(TrackPlan.USUAL.with(theme).with(TrackLength.MEDIUM));
        for (Map.Entry<BlockPos, String> block : track.blocks().entrySet()) {
            String name = block.getValue().replaceAll("\\[.*", "");
            assertNotNull(Material.matchMaterial(name), name);
        }
    }

    @Test
    void theOvalIsFineForEveryLength() {
        for (TrackLength length : TrackLength.values()) {
            Centerline oval = OwnCourse.oval(length);
            assertEquals(length.blocks(), oval.length(), 1);
            assertTrue(oval.gap() >= OwnCourse.MIN_GAP);
        }
    }

    /** Players would notice if every own course was the oval. */
    @Test
    void ownCoursesDiffer() {
        for (TrackLength length : TrackLength.values()) {
            Centerline oval = OwnCourse.oval(length);
            Set<Double> lengths = new HashSet<>();
            for (int seed = 0; seed < 20; seed++) {
                Centerline own = OwnCourse.create(length, seed);
                assertEquals(own.length(), OwnCourse.create(length, seed).length());
                if (own.pieces().size() != oval.pieces().size()) lengths.add(own.length());
            }
            assertTrue(lengths.size() >= 18, length + ": only " + lengths.size() + " different ones");
        }
    }
}
