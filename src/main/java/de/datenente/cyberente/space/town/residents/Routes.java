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

import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.town.TownLayout;
import de.datenente.cyberente.space.town.TownLayout.Movement;
import de.datenente.cyberente.space.town.TownLayout.Spot;
import de.datenente.cyberente.space.town.TownLayout.Way;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.PriorityQueue;
import java.util.Set;

/** The shortest way from one spot of the town to another. Knows no world, from any thread. */
public final class Routes {

    /** On foot, also through the water. */
    public static final Set<Movement> EVERYWHERE = Set.of(Movement.WALK, Movement.SWIM);

    public static final Set<Movement> ON_FOOT = Set.of(Movement.WALK);

    /** Swimming is slower: nobody takes the pond for a small shortcut. */
    private static final double SWIM_COST = 1.7;

    /** One piece of a route: along {@code movement} to {@code to}. */
    record Leg(Spot to, Movement movement) {}

    private record Reached(String id, double cost) {}

    private record Next(Leg leg, double cost) {}

    private final Map<String, Spot> spots = new HashMap<>();
    private final Map<String, List<Next>> ways = new HashMap<>();

    public Routes(TownLayout layout) {
        layout.spots().forEach(spot -> this.spots.put(spot.id(), spot));
        for (Way way : layout.ways()) {
            Spot from = this.spots.get(way.from());
            Spot to = this.spots.get(way.to());
            double cost = distance(from, to) * (way.movement() == Movement.SWIM ? SWIM_COST : 1);
            add(from, new Next(new Leg(to, way.movement()), cost));
            add(to, new Next(new Leg(from, way.movement()), cost));
        }
    }

    private void add(Spot from, Next next) {
        this.ways.computeIfAbsent(from.id(), id -> new ArrayList<>()).add(next);
    }

    private static double distance(Spot from, Spot to) {
        BlockPos a = from.feet();
        BlockPos b = to.feet();
        return Math.hypot(a.x() - b.x(), a.z() - b.z());
    }

    /** @return nothing to go if it is the same spot; empty if no way of this kind leads there */
    Optional<List<Leg>> find(String from, String to, Set<Movement> allowed) {
        Map<String, Double> costs = new HashMap<>(Map.of(from, 0.0));
        Map<String, Leg> arrivals = new HashMap<>();
        Map<String, String> before = new HashMap<>();
        Set<String> done = new HashSet<>();
        PriorityQueue<Reached> open = new PriorityQueue<>(Comparator.comparingDouble(Reached::cost));
        open.add(new Reached(from, 0));
        while (!open.isEmpty()) {
            Reached here = open.remove();
            if (here.id().equals(to)) return Optional.of(path(to, arrivals, before));
            if (!done.add(here.id())) continue;
            for (Next next : this.ways.getOrDefault(here.id(), List.of())) {
                String id = next.leg().to().id();
                double cost = here.cost() + next.cost();
                if (!allowed.contains(next.leg().movement()) || cost >= costs.getOrDefault(id, Double.MAX_VALUE)) {
                    continue;
                }
                costs.put(id, cost);
                arrivals.put(id, next.leg());
                before.put(id, here.id());
                open.add(new Reached(id, cost));
            }
        }
        return Optional.empty();
    }

    private static List<Leg> path(String to, Map<String, Leg> arrivals, Map<String, String> before) {
        Deque<Leg> path = new ArrayDeque<>();
        for (String id = to; arrivals.containsKey(id); id = before.get(id)) path.addFirst(arrivals.get(id));
        return List.copyOf(path);
    }

    public boolean isReachable(String from, String to, Set<Movement> allowed) {
        return find(from, to, allowed).isPresent();
    }

    Optional<Spot> spot(String id) {
        return Optional.ofNullable(this.spots.get(id));
    }
}
