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

import de.datenente.cyberente.space.vehicles.ship.ParkingOffer.Place;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;
import org.bukkit.Location;
import org.bukkit.World;

/**
 * Where the parking help may put a ship: on the landing pads of a world, the nearest first, or else on ground that belongs to
 * nobody. Whether something stands there is up to {@link ShipLanding}.
 *
 * @param pads all finished ones of a world; from any thread
 * @param isProtected where nobody may build, and so nobody parks beside the pads; from any thread
 */
public record ParkingPlaces(Function<World, List<Location>> pads, Predicate<Location> isProtected) {

    /** A pad can be this far below the ship, or above it. */
    static final double MAX_BELOW = 96;

    static final double MAX_ABOVE = 24;

    /** Ground no further to the side than this: one ring of {@link ShipLanding#around}. */
    private static final double GROUND_RANGE = 12;

    /** Places of the same kind that are looked at together, on the region of the first one. */
    record Choice(Place kind, List<Location> spots) {}

    /** Each pad on its own, as they can belong to different regions. */
    List<Choice> pads(Location ship, double range) {
        return this.pads.apply(ship.getWorld()).stream()
                .filter(pad -> isNear(ship, pad, range))
                .sorted(Comparator.comparingDouble(pad -> aside(ship, pad)))
                .map(pad -> new Choice(Place.PAD, List.of(pad)))
                .toList();
    }

    private static boolean isNear(Location ship, Location pad, double range) {
        double below = ship.getY() - pad.getY();
        return below <= MAX_BELOW && below >= -MAX_ABOVE && aside(ship, pad) <= range;
    }

    /** Without the height. */
    private static double aside(Location ship, Location pad) {
        return Math.hypot(ship.getX() - pad.getX(), ship.getZ() - pad.getZ());
    }

    /**
     * The ground below the ship and right beside it.
     *
     * @param below where the ground is
     * @param half half the width of the ground the ship needs
     * @return none or one
     */
    List<Choice> ground(Location below, int half) {
        List<Location> spots = ShipLanding.around(below).stream()
                .filter(spot -> aside(below, spot) <= GROUND_RANGE)
                .filter(spot -> isFree(spot, half))
                .toList();
        return spots.isEmpty() ? List.of() : List.of(new Choice(Place.GROUND, spots));
    }

    private boolean isFree(Location spot, int half) {
        World world = spot.getWorld();
        List<Location> edges = new ArrayList<>();
        for (int x = -half; x <= half; x += half) {
            for (int z = -half; z <= half; z += half) edges.add(spot.clone().add(x, 0, z));
        }
        return edges.stream().allMatch(edge -> world.getWorldBorder().isInside(edge) && !this.isProtected.test(edge));
    }
}
