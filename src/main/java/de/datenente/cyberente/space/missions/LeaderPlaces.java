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
package de.datenente.cyberente.space.missions;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import org.bukkit.Location;

/** Where the leaders stand, for the way to them. From any thread. */
final class LeaderPlaces {

    private record Spot(UUID world, Leader leader) {}

    private final Map<Spot, Location> places = new ConcurrentHashMap<>();

    void put(Leader leader, Location place) {
        this.places.put(new Spot(place.getWorld().getUID(), leader), place);
    }

    void forget(UUID world) {
        this.places.keySet().removeIf(spot -> spot.world().equals(world));
    }

    /** Those with a place in this area, in their order. */
    List<Leader> in(Predicate<Location> area) {
        return this.places.entrySet().stream()
                .filter(place -> area.test(place.getValue()))
                .map(place -> place.getKey().leader())
                .distinct()
                .sorted()
                .toList();
    }

    /** The nearest of these leaders in the same world. */
    Optional<Location> nearest(Collection<Leader> leaders, Location from) {
        UUID world = from.getWorld().getUID();
        return leaders.stream()
                .map(leader -> this.places.get(new Spot(world, leader)))
                .filter(place -> place != null)
                .min(Comparator.comparingDouble(from::distanceSquared));
    }

    /** One of these leaders in another world, always the same one. */
    Optional<Location> elsewhere(Collection<Leader> leaders) {
        return this.places.entrySet().stream()
                .filter(place -> leaders.contains(place.getKey().leader()))
                .min(Comparator.comparing((Map.Entry<Spot, Location> place) ->
                                place.getKey().leader())
                        .thenComparing(place -> place.getKey().world()))
                .map(Map.Entry::getValue);
    }
}
