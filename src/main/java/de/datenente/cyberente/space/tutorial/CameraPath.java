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
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.util.Vector;

/**
 * The way of a camera through the Space Station. It goes through every frame at its time, and neither its speed nor its turning
 * changes in a jump (cubic Hermite curves). Each ends in the eyes of the player, so he takes over without a jump.
 *
 * @param frames at least two; the first begins at once
 */
record CameraPath(List<Frame> frames) {

    /**
     * Where the camera is and where it looks, in the lobby.
     *
     * @param ticks how long it takes from the frame before
     */
    record Frame(int ticks, Vector place, float yaw, float pitch) {

        static Frame of(int ticks, Vector place, Vector view) {
            Location look =
                    new Location(null, 0, 0, 0).setDirection(view.clone().subtract(place));
            return new Frame(ticks, place, look.getYaw(), look.getPitch());
        }

        static Frame of(int ticks, TutorialSpot spot) {
            return of(ticks, spot.eyes(), spot.view());
        }

        /** Over the shoulder of who stands there: he sees himself from behind. */
        static Frame behind(int ticks, TutorialSpot spot) {
            Vector back = spot.eyes().subtract(spot.view()).setY(0).normalize().multiply(BEHIND);
            return of(ticks, spot.eyes().add(back).add(new Vector(0, ABOVE, 0)), spot.eyes());
        }
    }

    private static final double BEHIND = 4;
    private static final double ABOVE = 0.9;

    private static final Vector STATION = new Vector(0.5, 104, 0.5);
    private static final Vector TRAINING = new Vector(32.5, 104, -31.5);
    private static final Vector BASES = new Vector(-31.5, 104, -31.5);

    /** Once around everything, from far away to its middle. */
    static final CameraPath AROUND_THE_STATION = new CameraPath(aroundTheStation());

    /** From outside: the whole station is behind the hall. */
    static final CameraPath INTO_THE_TRAINING = new CameraPath(List.of(
            Frame.of(0, new Vector(66, 122, -66), TRAINING),
            Frame.of(50, new Vector(46, 112, -44), TRAINING),
            Frame.behind(50, TutorialSpot.MOON_GROUND),
            Frame.of(40, TutorialSpot.MOON_GROUND)));

    /** Through the dome, past the globe to the models of the planets. */
    static final CameraPath INTO_THE_BASES = new CameraPath(List.of(
            Frame.of(0, new Vector(-8, 122, -8), BASES),
            Frame.of(50, new Vector(-24, 109, -26), TutorialSpot.MARS_MODEL.view()),
            Frame.behind(60, TutorialSpot.MOON_MODEL),
            Frame.of(40, TutorialSpot.MOON_MODEL)));

    CameraPath {
        if (frames.size() < 2) throw new IllegalArgumentException("a flight needs a start and an end");
        if (frames.stream().skip(1).anyMatch(frame -> frame.ticks() <= 0)) {
            throw new IllegalArgumentException("every part of a flight needs its time");
        }
        frames = List.copyOf(frames);
    }

    private static List<Frame> aroundTheStation() {
        List<Frame> frames = new ArrayList<>();
        for (int degrees = 25; degrees <= 225; degrees += 40) {
            double angle = Math.toRadians(degrees);
            double part = (degrees - 25) / 200.0;
            double radius = 70 - 20 * part;
            Vector place = new Vector(radius * Math.cos(angle), 142 - 18 * part, radius * Math.sin(angle));
            frames.add(Frame.of(frames.isEmpty() ? 0 : 40, place, STATION));
        }
        frames.add(Frame.behind(60, TutorialSpot.ORION));
        frames.add(Frame.of(40, TutorialSpot.ORION));
        return frames;
    }

    /** How long it takes. */
    int ticks() {
        return this.frames.stream().skip(1).mapToInt(Frame::ticks).sum();
    }

    Location at(World lobby, double ticks) {
        int next = 1;
        double since = Math.clamp(ticks, 0, ticks());
        while (next < this.frames.size() - 1 && since > this.frames.get(next).ticks()) {
            since -= this.frames.get(next).ticks();
            next++;
        }
        double[] values = new double[Value.values().length];
        for (Value value : Value.values()) values[value.ordinal()] = value(value, next, since);
        return new Location(lobby, values[0], values[1], values[2], (float) values[3], (float) values[4]);
    }

    // region Curve
    private enum Value {
        X,
        Y,
        Z,
        YAW,
        PITCH;

        double of(Frame frame) {
            return switch (this) {
                case X -> frame.place().getX();
                case Y -> frame.place().getY();
                case Z -> frame.place().getZ();
                case YAW -> frame.yaw();
                case PITCH -> frame.pitch();
            };
        }

        /** The short way around. */
        double between(Frame from, Frame to) {
            double change = of(to) - of(from);
            return this == YAW ? Math.IEEEremainder(change, 360) : change;
        }
    }

    /** @param next the frame it is on its way to */
    private double value(Value value, int next, double since) {
        Frame from = this.frames.get(next - 1);
        Frame to = this.frames.get(next);
        double part = since / to.ticks();
        double square = part * part;
        double cube = square * part;
        return value.of(from)
                + (3 * square - 2 * cube) * value.between(from, to)
                + (cube - 2 * square + part) * to.ticks() * speed(value, next - 1)
                + (cube - square) * to.ticks() * speed(value, next);
    }

    /** In a frame, per tick: that of the shorter part before and after it counts more. It starts and ends slowly. */
    private double speed(Value value, int index) {
        if (index == 0 || index == this.frames.size() - 1) return 0;
        Frame here = this.frames.get(index);
        Frame after = this.frames.get(index + 1);
        double before = value.between(this.frames.get(index - 1), here) / here.ticks();
        double then = value.between(here, after) / after.ticks();
        return (before * after.ticks() + then * here.ticks()) / (here.ticks() + after.ticks());
    }
    // endregion
}
