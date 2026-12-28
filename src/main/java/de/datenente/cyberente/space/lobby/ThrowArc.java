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
package de.datenente.cyberente.space.lobby;

import java.util.ArrayList;
import java.util.List;
import org.bukkit.util.Vector;

/**
 * How a player flies after getting a velocity, tick by tick as the game does it: first the move, then gravity and drag.
 * Because the drag to the sides is strong, most of the way is done at the start.
 */
final class ThrowArc {

    private static final double VERTICAL_DRAG = 0.98;
    private static final double HORIZONTAL_DRAG = 0.91;

    /** More than any throw in a lobby takes. */
    private static final int MAX_TICKS = 200;

    private static final int SEARCH_STEPS = 40;
    private static final double MAX_SPEED = 20;

    /** Blocks per tick², see {@code Attribute.GRAVITY}. */
    private final double gravity;

    ThrowArc(double gravity) {
        this.gravity = gravity;
    }

    /** The speed that carries straight up by this height. */
    double speedFor(double height) {
        double low = 0;
        double high = MAX_SPEED;
        for (int step = 0; step < SEARCH_STEPS; step++) {
            double middle = (low + high) / 2;
            if (heightOf(middle) < height) low = middle;
            else high = middle;
        }
        return high;
    }

    private double heightOf(double speed) {
        double height = 0;
        double up = speed;
        for (int tick = 0; tick < MAX_TICKS && up > 0; tick++) {
            height += up;
            up = fall(up);
        }
        return height;
    }

    private double fall(double up) {
        return (up - this.gravity) * VERTICAL_DRAG;
    }

    /**
     * The velocity that lands on the target.
     *
     * @param up its upward part; it has to reach above the target
     */
    Vector toward(Vector from, Vector target, double up) {
        int ticks = path(from, new Vector(0, up, 0), target.getY()).size() - 1;
        double reach = (1 - Math.pow(HORIZONTAL_DRAG, ticks)) / (1 - HORIZONTAL_DRAG);
        return new Vector((target.getX() - from.getX()) / reach, up, (target.getZ() - from.getZ()) / reach);
    }

    /** The feet at every tick from the start until they come down to this height. */
    List<Vector> path(Vector from, Vector velocity, double endY) {
        List<Vector> path = new ArrayList<>(List.of(from.clone()));
        Vector place = from.clone();
        Vector speed = velocity.clone();
        for (int tick = 0; tick < MAX_TICKS; tick++) {
            place.add(speed);
            boolean landed = speed.getY() < 0 && place.getY() <= endY;
            if (landed) place.setY(endY);
            path.add(place.clone());
            if (landed) break;
            speed = new Vector(speed.getX() * HORIZONTAL_DRAG, fall(speed.getY()), speed.getZ() * HORIZONTAL_DRAG);
        }
        return path;
    }

    /** The way straight up to the highest point. */
    List<Vector> rise(Vector from, double speed) {
        List<Vector> path = new ArrayList<>(List.of(from.clone()));
        Vector place = from.clone();
        for (double up = speed; up > 0; up = fall(up)) {
            place.setY(place.getY() + up);
            path.add(place.clone());
        }
        return path;
    }
}
