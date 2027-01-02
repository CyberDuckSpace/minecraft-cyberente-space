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
package de.datenente.cyberente.space.town.pond;

import de.datenente.cyberente.space.race.run.RaceClock;
import de.datenente.cyberente.space.race.track.Gate;
import de.datenente.cyberente.space.race.track.Point;
import de.datenente.cyberente.space.race.track.Spot;
import de.datenente.cyberente.space.race.track.StartGrid;
import de.datenente.cyberente.space.race.track.Track;
import de.datenente.cyberente.space.town.TownLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

/**
 * The course on the water of a town: gates between two buoys each, out to the last but one and back again, then through the last one,
 * which is behind the start, and over the start line. Without server, relative to the middle of the town.
 *
 * @param track its first gate is the start and the finish
 */
public record PondCourse(Track track) {

    /** Of a boat that is steered with care (blocks per second). At full speed it is about twice as fast. */
    private static final double FIRST_SPEED = 3.0;

    /** Each lap of a mission has to be faster than the one before, up to here. */
    private static final double MORE_SPEED = 0.5;

    private static final double LAST_SPEED = 4.0;
    private static final int MIN_GATES = 3;
    private static final double HALF_BLOCK = 0.5;

    /** Where a boat is put: a little deeper than the surface, which is not quite as high as a block. */
    static final double WATER_LEVEL = 0.6;

    // The boats in front of the line: rows one behind the other (blocks)
    private static final double TO_LINE = 3.0;
    private static final double ROW = 3.2;
    private static final int IN_ROW = 4;
    private static final double BESIDE = 1.7;

    private record Buoys(Point left, Point right) {

        Point middle() {
            return new Point((this.left.x() + this.right.x()) / 2, (this.left.z() + this.right.z()) / 2);
        }

        Gate towards(Point next) {
            double across = Math.atan2(this.left.x() - this.right.x(), this.right.z() - this.left.z());
            double turn = middle().headingTo(next) - across;
            double heading = Math.cos(turn) < 0 ? across + Math.PI : across;
            return Gate.bothWays(new Spot(middle(), WATER_LEVEL, heading), this.left.distance(this.right) / 2);
        }
    }

    /** Two buoys in a row are a gate; empty if there are not enough. */
    public static Optional<PondCourse> of(TownLayout layout) {
        List<Point> all = layout.spots(TownLayout.Kind.BUOY).stream()
                .map(spot -> new Point(spot.feet().x() + HALF_BLOCK, spot.feet().z() + HALF_BLOCK))
                .toList();
        List<Buoys> built = new ArrayList<>();
        for (int i = 1; i < all.size(); i += 2) built.add(new Buoys(all.get(i - 1), all.get(i)));
        if (built.size() < MIN_GATES) return Optional.empty();
        int turn = built.size() - 2;
        List<Buoys> passed = IntStream.concat(
                        IntStream.rangeClosed(0, turn), IntStream.iterate(turn - 1, i -> i >= 0, i -> i - 1))
                .mapToObj(built::get)
                .collect(java.util.stream.Collectors.toCollection(ArrayList::new));
        passed.add(built.getLast());
        List<Gate> gates = IntStream.range(0, passed.size())
                .mapToObj(index -> passed.get(index)
                        .towards(passed.get((index + 1) % passed.size()).middle()))
                .toList();
        return Optional.of(
                new PondCourse(Track.open(gates, grid(gates.getFirst().spot()))));
    }

    private static List<Spot> grid(Spot line) {
        return IntStream.range(0, StartGrid.PLACES)
                .mapToObj(place -> {
                    double behind = TO_LINE + place / IN_ROW * ROW;
                    double side = (place % IN_ROW - (IN_ROW - 1) / 2.0) * BESIDE;
                    return new Spot(line.at().ahead(line.heading(), -behind, side), line.y(), line.heading());
                })
                .toList();
    }

    /** Where a boat lies that is turned to the first gate. */
    public Spot berth(Point place) {
        return new Spot(
                place,
                WATER_LEVEL,
                place.headingTo(this.track.gates().getFirst().spot().at()));
    }

    /** From the start through all gates to the finish (blocks). */
    double length() {
        return this.track.line().length();
    }

    /** @param lap of the stage of a mission, from 0 */
    public long limitMillis(int lap) {
        double speed = Math.min(LAST_SPEED, FIRST_SPEED + lap * MORE_SPEED);
        return Math.round(length() / speed * 1000);
    }

    /** How long a boat has for the rest of its lap. */
    public static long leftMillis(long limitMillis, double lapTicks) {
        return limitMillis - RaceClock.millis(lapTicks);
    }
}
