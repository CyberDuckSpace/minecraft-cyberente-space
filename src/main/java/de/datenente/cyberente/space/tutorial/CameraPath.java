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
package de.datenente.cyberente.space.tutorial;

import de.datenente.cyberente.space.lobby.TutorialSpot;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.DoubleStream;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.util.Vector;

/**
 * The way of a camera through the Space Station, smooth from frame to frame. Each ends in the eyes of the player, so he takes over
 * without a jump.
 *
 * @param frames at least two
 * @param ticks how long it takes
 */
record CameraPath(List<Frame> frames, int ticks) {

    /** Where the camera is and what it looks at, in the lobby. */
    record Frame(Vector place, Vector view) {
        static Frame of(double x, double y, double z, Vector view) {
            return new Frame(new Vector(x, y, z), view);
        }

        static Frame of(TutorialSpot spot) {
            return new Frame(spot.eyes(), spot.view());
        }
    }

    private static final Vector STATION = new Vector(0.5, 104, 0.5);
    private static final Vector TRAINING = new Vector(32.5, 104, -31.5);
    private static final Vector BASES = new Vector(-31.5, 104, -31.5);

    /** Once around everything, from far away to its middle. */
    static final CameraPath AROUND_THE_STATION = new CameraPath(aroundTheStation(), 260);

    /** From outside: the whole station is behind the hall. */
    static final CameraPath INTO_THE_TRAINING = new CameraPath(
            List.of(
                    Frame.of(66, 122, -66, TRAINING),
                    Frame.of(46, 112, -44, TRAINING),
                    Frame.of(TutorialSpot.MOON_GROUND)),
            120);

    /** Through the dome, past the globe to the models of the planets. */
    static final CameraPath INTO_THE_BASES = new CameraPath(
            List.of(
                    Frame.of(-8, 122, -8, BASES),
                    Frame.of(-24, 109, -26, TutorialSpot.MARS_MODEL.view()),
                    Frame.of(TutorialSpot.MOON_MODEL)),
            140);

    CameraPath {
        if (frames.size() < 2) throw new IllegalArgumentException("a flight needs a start and an end");
        frames = List.copyOf(frames);
    }

    private static List<Frame> aroundTheStation() {
        List<Frame> frames = new ArrayList<>(DoubleStream.of(25, 65, 105, 145, 185, 225)
                .mapToObj(degrees -> {
                    double angle = Math.toRadians(degrees);
                    double part = (degrees - 25) / 200;
                    double radius = 70 - 20 * part;
                    return Frame.of(radius * Math.cos(angle), 142 - 18 * part, radius * Math.sin(angle), STATION);
                })
                .toList());
        frames.add(Frame.of(TutorialSpot.ORION));
        return frames;
    }

    /** @param part 0 at the start, 1 at the end; slower near both */
    Location at(World lobby, double part) {
        double eased = part * part * (3 - 2 * part);
        double along = eased * (this.frames.size() - 1);
        int from = (int) Math.min(along, this.frames.size() - 2);
        double between = along - from;
        Vector place = curve(from, between, true);
        Vector view = curve(from, between, false);
        return place.toLocation(lobby).setDirection(view.subtract(place));
    }

    /** Catmull-Rom: through every frame without a corner. */
    private Vector curve(int from, double part, boolean isPlace) {
        Vector before = vector(from - 1, isPlace);
        Vector start = vector(from, isPlace);
        Vector end = vector(from + 1, isPlace);
        Vector after = vector(from + 2, isPlace);
        double square = part * part;
        double cube = square * part;
        return before.multiply(-cube + 2 * square - part)
                .add(start.multiply(3 * cube - 5 * square + 2))
                .add(end.multiply(-3 * cube + 4 * square + part))
                .add(after.multiply(cube - square))
                .multiply(0.5);
    }

    private Vector vector(int index, boolean isPlace) {
        Frame frame = this.frames.get(Math.clamp(index, 0, this.frames.size() - 1));
        return (isPlace ? frame.place() : frame.view()).clone();
    }
}
