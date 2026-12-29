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
import java.util.Random;

/**
 * Courses with random bends. The corners go around the middle one after the other, so the road does not cross itself; what comes
 * too close to itself or has bends that are too tight is thrown away and tried again.
 */
final class OwnCourse {

    /** The fastest car (100 km/h) takes this bend without braking: it turns 5 degrees a tick. */
    static final double MIN_RADIUS = 16;

    static final double MAX_RADIUS = 38;

    /** Between the middle of two parts of the road: both roads, their kerbs and something in between. */
    static final double MIN_GAP = 24;

    /** How much longer or shorter than asked it may be. */
    static final double TOLERANCE = 0.12;

    /** The largest course has to fit into its place in the world. */
    static final double MAX_EXTENT = 620;

    private static final int TRIES = 400;
    private static final int SCALINGS = 4;

    /** How close to the middle a corner may come, as part of the distance of the outermost. */
    private static final double INNERMOST = 0.4;

    private static final double JITTER = 0.6;

    private OwnCourse() {}

    /** The same number always gives the same course. */
    static Centerline create(TrackLength length, long seed) {
        Random random = new Random(seed);
        for (int attempt = 0; attempt < TRIES; attempt++) {
            Optional<Centerline> found = attempt(length, random);
            if (found.isPresent()) return found.get();
        }
        return oval(length);
    }

    private static Optional<Centerline> attempt(TrackLength length, Random random) {
        int count = random.nextInt(length.minCorners(), length.maxCorners() + 1);
        boolean isMirrored = random.nextBoolean();
        List<Corner> corners = new ArrayList<>();
        for (int index = 0; index < count; index++) {
            double angle = 2 * Math.PI * (index + JITTER * (random.nextDouble() - 0.5)) / count;
            double distance = INNERMOST + (1 - INNERMOST) * random.nextDouble();
            Point at = new Point(Math.cos(angle) * distance, Math.sin(isMirrored ? -angle : angle) * distance);
            corners.add(new Corner(at, random.nextDouble(MIN_RADIUS, MAX_RADIUS)));
        }
        double scale = length.blocks() / outline(corners);
        for (int step = 0; step < SCALINGS; step++) {
            Optional<Centerline> line = Centerline.of(scaled(corners, scale));
            if (line.isEmpty()) return line;
            double part = line.get().length() / length.blocks();
            if (Math.abs(part - 1) <= TOLERANCE) return line.filter(OwnCourse::isFine);
            scale /= part;
        }
        return Optional.empty();
    }

    private static boolean isFine(Centerline line) {
        return line.gap() >= MIN_GAP && line.extent() <= MAX_EXTENT;
    }

    private static double outline(List<Corner> corners) {
        double length = 0;
        for (int index = 0; index < corners.size(); index++) {
            Corner next = corners.get((index + 1) % corners.size());
            length += corners.get(index).at().distance(next.at());
        }
        return length;
    }

    /** Only the places: the bends stay as wide as they are. */
    private static List<Corner> scaled(List<Corner> corners, double scale) {
        return corners.stream()
                .map(corner -> new Corner(
                        new Point(corner.at().x() * scale, corner.at().z() * scale), corner.radius()))
                .toList();
    }

    /** Always works: two straights and two half circles. */
    static Centerline oval(TrackLength length) {
        double radius = Math.min(MAX_RADIUS, length.blocks() / 12.0);
        double straight = (length.blocks() - 2 * Math.PI * radius) / 2;
        double x = straight / 2 + radius;
        return Centerline.of(List.of(
                        new Corner(new Point(-x, -radius), radius),
                        new Corner(new Point(x, -radius), radius),
                        new Corner(new Point(x, radius), radius),
                        new Corner(new Point(-x, radius), radius)))
                .orElseThrow();
    }
}
