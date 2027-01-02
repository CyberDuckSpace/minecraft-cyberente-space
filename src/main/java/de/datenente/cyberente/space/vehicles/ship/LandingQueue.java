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
package de.datenente.cyberente.space.vehicles.ship;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.Location;

/**
 * Which ship comes down where: only one at a time is on its way to a landing place, the others wait above it, one after the
 * other. Any thread: the ships can be in different regions. After a restart nobody is on the way any more.
 */
public final class LandingQueue {

    /**
     * A place to land.
     *
     * @param isFree nothing stands there at the moment
     */
    record Choice(Location place, boolean isFree) {}

    private record Spot(UUID world, int x, int z) {

        static Spot of(Location place) {
            return new Spot(place.getWorld().getUID(), place.getBlockX(), place.getBlockZ());
        }
    }

    private final Map<Spot, List<Berth>> berths = new HashMap<>();

    /** Takes the first place that is free and nobody flies to, or else one of those with the fewest others before. */
    synchronized Berth reserve(UUID ship, List<Choice> choices) {
        Choice best = choices.stream().min(Comparator.comparingInt(this::ahead)).orElseThrow();
        return add(ship, best, choices);
    }

    /** Takes the first place that is free and nobody flies to. */
    synchronized Optional<Berth> reserveFree(UUID ship, List<Choice> choices) {
        return free(choices).map(choice -> add(ship, choice, choices));
    }

    /** The first place that is free and nobody flies to, without taking it. */
    synchronized Optional<Choice> free(List<Choice> choices) {
        return choices.stream().filter(choice -> ahead(choice) == 0).findFirst();
    }

    private Berth add(UUID ship, Choice choice, List<Choice> choices) {
        List<Location> all = choices.stream().map(Choice::place).toList();
        Berth berth = new Berth(ship, choice.place(), all);
        this.berths
                .computeIfAbsent(Spot.of(choice.place()), spot -> new ArrayList<>())
                .add(berth);
        return berth;
    }

    private int ahead(Choice choice) {
        int onTheWay =
                this.berths.getOrDefault(Spot.of(choice.place()), List.of()).size();
        return choice.isFree() ? onTheWay : onTheWay + 1;
    }

    /** Whether this ship is on its way to a place or waits above one. */
    synchronized boolean holds(UUID ship) {
        return this.berths.values().stream().flatMap(List::stream).anyMatch(berth -> berth.ship.equals(ship));
    }

    /** The place of one ship in the queue; whoever has it must release it in the end. */
    final class Berth {

        private final UUID ship;
        private final Location place;
        private final List<Location> all;
        private boolean hasArrived;

        private Berth(UUID ship, Location place, List<Location> all) {
            this.ship = ship;
            this.place = place.clone();
            this.all = all;
        }

        Location place() {
            return this.place.clone();
        }

        /** All landing places there. */
        List<Location> all() {
            return this.all;
        }

        /** How many others come first; 0 = this ship is the next to land. */
        int position() {
            synchronized (LandingQueue.this) {
                List<Berth> queue = LandingQueue.this.berths.get(Spot.of(this.place));
                return queue == null ? 0 : Math.max(0, queue.indexOf(this));
            }
        }

        /** The ship is there now: before those that are still on the way, so nobody has to fly through another. */
        void arrive() {
            synchronized (LandingQueue.this) {
                List<Berth> queue = LandingQueue.this.berths.get(Spot.of(this.place));
                if (this.hasArrived || queue == null || !queue.remove(this)) return;
                this.hasArrived = true;
                queue.add((int) queue.stream().filter(other -> other.hasArrived).count(), this);
            }
        }

        void release() {
            synchronized (LandingQueue.this) {
                LandingQueue.this.berths.computeIfPresent(Spot.of(this.place), (spot, queue) -> {
                    queue.remove(this);
                    return queue.isEmpty() ? null : queue;
                });
            }
        }
    }
}
