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

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

/**
 * The middle of the road: one lap of straights and curves, closed by construction. Places on it are given by how far they are
 * from the start line, in blocks. The middle of the course is at 0/0.
 */
public final class Centerline {

    /** So much straight road the grid and the first metres need. */
    static final double START_STRAIGHT = StartGrid.LENGTH + StartGrid.RUN_UP;

    /** So far around the last known place {@link #nearest} looks (blocks). */
    private static final int SEARCH = 24;

    /** Closer than this along the road two places are neighbours, not another part of it. */
    private static final int SAME_PART = 30;

    private static final double FULL_TURN = 2 * Math.PI;

    private final List<Piece> pieces;
    private final double length;

    /** One point for each block of road. */
    private final List<Point> points;

    private Centerline(List<Piece> pieces) {
        this.pieces = List.copyOf(pieces);
        this.length = pieces.stream().mapToDouble(Piece::length).sum();
        this.points = IntStream.range(0, (int) Math.ceil(this.length))
                .mapToObj(this::at)
                .toList();
    }

    /** Empty if the curves do not fit between the corners, or if there is no straight that is long enough for the start. */
    static Optional<Centerline> of(List<Corner> corners) {
        int count = corners.size();
        List<Piece> pieces = new ArrayList<>();
        for (int index = 0; index < count; index++) {
            Point before = corners.get(Math.floorMod(index - 1, count)).at();
            Corner corner = corners.get(index);
            Corner next = corners.get((index + 1) % count);
            Point after = next.at();
            double heading = before.headingTo(corner.at());
            double turn = turn(before, corner.at(), after);
            double tangent = tangent(corner, turn);
            if (turn != 0) {
                double curvature = Math.signum(turn) / corner.radius();
                pieces.add(new Piece(
                        corner.at().ahead(heading, -tangent, 0), heading, Math.abs(turn) * corner.radius(), curvature));
            }
            Point beyond = corners.get((index + 2) % count).at();
            double nextTangent = tangent(next, turn(corner.at(), after, beyond));
            double room = corner.at().distance(after) - tangent - nextTangent;
            if (room < 0) return Optional.empty();
            double way = corner.at().headingTo(after);
            pieces.add(new Piece(corner.at().ahead(way, tangent, 0), way, room, 0));
        }
        return startOnLongestStraight(pieces).map(Centerline::new).map(Centerline::centered);
    }

    /** Straight from point to point and back to the first one, where the start is. */
    static Centerline through(List<Point> points) {
        return new Centerline(IntStream.range(0, points.size())
                .mapToObj(index -> Piece.straight(points.get(index), points.get((index + 1) % points.size())))
                .toList());
    }

    /** How far to turn at a corner, positive to the right. */
    private static double turn(Point before, Point corner, Point after) {
        return wrap(corner.headingTo(after) - before.headingTo(corner));
    }

    /** From the corner to where its curve begins. */
    private static double tangent(Corner corner, double turn) {
        return corner.radius() * Math.tan(Math.abs(turn) / 2);
    }

    static double wrap(double angle) {
        return Math.IEEEremainder(angle, FULL_TURN);
    }

    private static Optional<List<Piece>> startOnLongestStraight(List<Piece> pieces) {
        int longest = IntStream.range(0, pieces.size())
                .filter(index -> pieces.get(index).isStraight())
                .boxed()
                .max((one, two) ->
                        Double.compare(pieces.get(one).length(), pieces.get(two).length()))
                .orElseThrow();
        Piece straight = pieces.get(longest);
        if (straight.length() < START_STRAIGHT) return Optional.empty();
        double line = (straight.length() - START_STRAIGHT) / 2 + StartGrid.LENGTH;
        List<Piece> lap = new ArrayList<>();
        lap.add(straight.from(line));
        for (int step = 1; step < pieces.size(); step++) lap.add(pieces.get((longest + step) % pieces.size()));
        lap.add(straight.until(line));
        return Optional.of(lap);
    }

    /** Moved by whole blocks. */
    private Centerline centered() {
        double minX = this.points.stream().mapToDouble(Point::x).min().orElseThrow();
        double maxX = this.points.stream().mapToDouble(Point::x).max().orElseThrow();
        double minZ = this.points.stream().mapToDouble(Point::z).min().orElseThrow();
        double maxZ = this.points.stream().mapToDouble(Point::z).max().orElseThrow();
        double dx = -Math.rint((minX + maxX) / 2);
        double dz = -Math.rint((minZ + maxZ) / 2);
        return new Centerline(
                this.pieces.stream().map(piece -> piece.moved(dx, dz)).toList());
    }

    public double length() {
        return this.length;
    }

    List<Piece> pieces() {
        return this.pieces;
    }

    // region Places
    private record Spot(Piece piece, double distance) {}

    private Spot spot(double place) {
        double left = wrapPlace(place);
        for (Piece piece : this.pieces) {
            if (left <= piece.length()) return new Spot(piece, left);
            left -= piece.length();
        }
        Piece last = this.pieces.getLast();
        return new Spot(last, last.length());
    }

    /** From 0 to the length of the lap; behind the line is the end of the lap. */
    double wrapPlace(double place) {
        double wrapped = place % this.length;
        return wrapped < 0 ? wrapped + this.length : wrapped;
    }

    public Point at(double place) {
        Spot spot = spot(place);
        return spot.piece().at(spot.distance());
    }

    /** Where the road leads there, see {@link Point#headingTo}. */
    public double headingAt(double place) {
        Spot spot = spot(place);
        return spot.piece().headingAt(spot.distance());
    }

    /** The place on the road next to somebody, by blocks. {@code last} is where they were a moment ago. */
    public double nearest(Point somebody, double last) {
        int size = this.points.size();
        int around = (int) Math.round(wrapPlace(last));
        int best = Math.floorMod(around, size);
        double distance = Double.MAX_VALUE;
        for (int index = around - SEARCH; index <= around + SEARCH; index++) {
            int point = Math.floorMod(index, size);
            double found = this.points.get(point).distance(somebody);
            if (found >= distance) continue;
            distance = found;
            best = point;
        }
        return best;
    }

    /** How close the road comes to another part of itself; 0 if it crosses itself. */
    double gap() {
        double gap = Double.MAX_VALUE;
        int size = this.points.size();
        for (int one = 0; one < size; one++) {
            for (int two = one + SAME_PART; two < size; two++) {
                if (size - (two - one) < SAME_PART) break;
                gap = Math.min(gap, this.points.get(one).distance(this.points.get(two)));
            }
        }
        return gap;
    }

    /** The larger side of the rectangle around it. */
    double extent() {
        return 2
                * this.points.stream()
                        .mapToDouble(point -> Math.max(Math.abs(point.x()), Math.abs(point.z())))
                        .max()
                        .orElseThrow();
    }
    // endregion
}
