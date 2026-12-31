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
import org.jspecify.annotations.Nullable;

/** The easiest way through a landscape: around trees, cliffs and buildings, and over water only if there is no other way. */
final class RoadSearch {

    /** A step up or down is as long as so many flat ones. */
    private static final double CLIMB = 3;

    private static final double WATER = 5;

    /** For each block the road is cut into the ground or raised over it. */
    private static final double WORK = 4;

    /** A road that comes back to a column at another height does so within this many steps. */
    private static final int LOOK_BACK = 64;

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

    /**
     * A piece of the road.
     *
     * @param height of the block one walks on: mostly that of the ground
     */
    record Place(Column column, int height) {}

    interface Land {

        /** Empty where no road may go. */
        Optional<Ground> at(Column column);

        /** How deep a road may be cut into the ground of a column where one may go; its height if not at all. */
        int lowest(Column column);
    }

    /** @param before the piece that leads here, none at the start */
    private record Step(Place place, double cost, @Nullable Step before) {}

    private final Land land;
    private final int work;
    private final Map<Place, Step> reached = new HashMap<>();
    private final PriorityQueue<Step> open = new PriorityQueue<>(Comparator.comparingDouble(Step::cost));

    private RoadSearch(Land land, int work) {
        this.land = land;
        this.work = work;
    }

    /**
     * From the start to the nearest of the ends, both included and on the ground; empty if none can be reached.
     *
     * @param work so many blocks the road may lie below or above the ground
     */
    static List<Place> find(Column start, Set<Column> ends, Land land, int work) {
        return land.at(start)
                .map(ground -> new RoadSearch(land, work).find(new Place(start, ground.height()), ends))
                .orElse(List.of());
    }

    private List<Place> find(Place start, Set<Column> ends) {
        reach(new Step(start, 0, null));
        while (!this.open.isEmpty()) {
            Step step = this.open.remove();
            Place place = step.place();
            if (step != this.reached.get(place)) continue;
            if (ends.contains(place.column()) && isOnGround(place)) return road(step);
            for (int[] way : STEPS) {
                Column next = place.column().next(way);
                this.land.at(next).ifPresent(ground -> goOn(step, next, ground));
            }
        }
        return List.of();
    }

    private void reach(Step step) {
        this.reached.put(step.place(), step);
        this.open.add(step);
    }

    private void goOn(Step from, Column column, Ground ground) {
        int height = from.place().height();
        for (int next = height - 1; next <= height + 1; next++) {
            if (!isAllowed(column, ground, next)) continue;
            Place place = new Place(column, next);
            double cost = from.cost() + cost(height, next, ground);
            Step known = this.reached.get(place);
            if (known != null && cost >= known.cost() || isCrossed(from, column)) continue;
            reach(new Step(place, cost, from));
        }
    }

    private static double cost(int from, int to, Ground ground) {
        return 1 + CLIMB * Math.abs(to - from) + (ground.isWater() ? WATER : 0) + WORK * Math.abs(to - ground.height());
    }

    private boolean isAllowed(Column column, Ground ground, int height) {
        if (Math.abs(height - ground.height()) > this.work) return false;
        return height >= ground.height() || height >= this.land.lowest(column);
    }

    /** A column has only one height: the road must not climb by going to and fro or over itself. */
    private boolean isCrossed(Step last, Column column) {
        if (this.work == 0) return false;
        Step step = last;
        for (int i = 0; step != null && i < LOOK_BACK; i++) {
            if (step.place().column().equals(column)) return true;
            step = step.before();
        }
        return false;
    }

    private boolean isOnGround(Place place) {
        return this.land
                .at(place.column())
                .filter(ground -> ground.height() == place.height())
                .isPresent();
    }

    private static List<Place> road(Step end) {
        List<Place> road = new ArrayList<>();
        for (Step step = end; step != null; step = step.before()) road.add(step.place());
        Collections.reverse(road);
        long columns = road.stream().map(Place::column).distinct().count();
        return columns == road.size() ? List.copyOf(road) : List.of();
    }
}
