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
package de.datenente.cyberente.space.town.road;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.PriorityQueue;
import java.util.Set;

/** The easiest way through a landscape: around trees, cliffs and buildings, and over water only if there is no other way. */
final class RoadSearch {

    /** A step up or down is as long as so many flat ones. */
    private static final double CLIMB = 3;

    private static final double WATER = 5;
    private static final int[][] STEPS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    /** Seen from above, in the world. */
    record Column(int x, int z) {

        Column next(int[] step) {
            return new Column(this.x + step[0], this.z + step[1]);
        }
    }

    /**
     * What is in a column.
     *
     * @param height of the block one walks on, on water of its surface
     */
    record Ground(int height, boolean isWater) {}

    /** Empty where no road may go. */
    @FunctionalInterface
    interface Land {
        Optional<Ground> at(Column column);
    }

    private record Step(Column column, double cost) {}

    private RoadSearch() {}

    /** From the start to the nearest of the ends, both included; empty if none can be reached. */
    static List<Column> find(Column start, Set<Column> ends, Land land) {
        Map<Column, Double> costs = new HashMap<>(Map.of(start, 0.0));
        Map<Column, Column> before = new HashMap<>();
        PriorityQueue<Step> open = new PriorityQueue<>(Comparator.comparingDouble(Step::cost));
        open.add(new Step(start, 0));
        while (!open.isEmpty()) {
            Step step = open.remove();
            Column column = step.column();
            if (step.cost() > costs.get(column)) continue;
            if (ends.contains(column)) return back(column, before);
            Optional<Ground> from = land.at(column);
            if (from.isEmpty()) continue;
            for (int[] way : STEPS) {
                Column next = column.next(way);
                Optional<Ground> to = land.at(next);
                if (to.isEmpty() || Math.abs(to.get().height() - from.get().height()) > 1) continue;
                double cost = step.cost() + cost(from.get(), to.get());
                if (cost >= costs.getOrDefault(next, Double.MAX_VALUE)) continue;
                costs.put(next, cost);
                before.put(next, column);
                open.add(new Step(next, cost));
            }
        }
        return List.of();
    }

    private static double cost(Ground from, Ground to) {
        return 1 + CLIMB * Math.abs(to.height() - from.height()) + (to.isWater() ? WATER : 0);
    }

    private static List<Column> back(Column end, Map<Column, Column> before) {
        List<Column> road = new ArrayList<>();
        for (Column column = end; column != null; column = before.get(column)) road.add(column);
        Collections.reverse(road);
        return List.copyOf(road);
    }
}
