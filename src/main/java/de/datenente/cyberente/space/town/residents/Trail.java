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
package de.datenente.cyberente.space.town.residents;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;
import java.util.Optional;
import org.bukkit.util.Vector;

/** The last blocks somebody has gone, so others can go exactly the same way. Knows no world. */
final class Trail {

    /** @param swims whether it was in the water there */
    record Point(Vector place, boolean swims) {}

    private final double length;

    /** The newest first. */
    private final Deque<Point> points = new ArrayDeque<>();

    /** @param length how much of the way is kept (blocks) */
    Trail(double length, Vector start, boolean swims) {
        this.length = length;
        restart(start, swims);
    }

    /** Forgets the way until now. */
    void restart(Vector place, boolean swims) {
        this.points.clear();
        this.points.add(new Point(place.clone(), swims));
    }

    void add(Vector place, boolean swims) {
        this.points.addFirst(new Point(place.clone(), swims));
        double way = 0;
        Iterator<Point> older = this.points.iterator();
        Point before = older.next();
        while (older.hasNext()) {
            Point point = older.next();
            if (way >= this.length) {
                older.remove();
                continue;
            }
            way += before.place().distance(point.place());
            before = point;
        }
    }

    Point end() {
        return this.points.getFirst();
    }

    /**
     * @param behind blocks back from the end, along the way
     * @return empty if the way is not that long yet
     */
    Optional<Point> at(double behind) {
        double rest = behind;
        Point before = null;
        for (Point point : this.points) {
            if (before != null) {
                double way = before.place().distance(point.place());
                if (way >= rest && way > 0) {
                    Vector between = point.place().clone().subtract(before.place());
                    Vector place = before.place().clone().add(between.multiply(rest / way));
                    return Optional.of(new Point(place, rest * 2 < way ? before.swims() : point.swims()));
                }
                rest -= way;
            }
            before = point;
        }
        return Optional.empty();
    }
}
