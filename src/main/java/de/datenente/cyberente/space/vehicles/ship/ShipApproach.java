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

import de.datenente.cyberente.space.vehicles.ship.LandingQueue.Berth;
import de.datenente.cyberente.space.vehicles.ship.flight.ShipTrip;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import org.bukkit.Location;
import org.jspecify.annotations.Nullable;

/**
 * Where a {@link Ship} comes down: whether its landing place is free, and otherwise how high above it the ship waits. On the
 * region of the ship.
 */
final class ShipApproach {

    /** It looks this often who is below. */
    static final int LOOK_INTERVAL_TICKS = 10;

    /** After the landing the others see the ship itself, but its root needs a moment to follow. */
    static final int LANDED_TICKS = 20;

    private final Ship ship;
    private final ShipGround ground;

    private @Nullable Berth berth;

    /** All landing places at the destination, also after the ship has given up its own. */
    private List<Location> places = List.of();

    private Optional<ShipTraffic.Obstacle> obstacle = Optional.empty();
    private int lookedAt = -LOOK_INTERVAL_TICKS;

    /** When it has landed, or -1. */
    private int landedAt = -1;

    ShipApproach(Ship ship, ShipGround ground) {
        this.ship = ship;
        this.ground = ground;
    }

    // region Place in the queue
    void take(Berth next) {
        release();
        this.berth = next;
        this.places = next.all();
    }

    /** Where it is going to land. */
    @Nullable Location goal() {
        return this.berth == null ? null : this.berth.place();
    }

    /** The ship is above its landing place now. */
    void arrive(Berth next) {
        take(next);
        next.arrive();
    }

    /** The ship changes the world: somebody else takes care of the place in the queue. */
    @Nullable Berth handOver() {
        Berth mine = this.berth;
        this.berth = null;
        return mine;
    }

    void release() {
        Berth mine = handOver();
        if (mine != null) mine.release();
        this.landedAt = -1;
    }

    void landed() {
        this.landedAt = this.ship.ticks();
    }

    /** Every tick. */
    void watch() {
        if (this.landedAt >= 0 && this.ship.ticks() - this.landedAt >= LANDED_TICKS) release();
    }

    List<Location> places() {
        return this.places;
    }
    // endregion

    /** The height where the ship has to stop at the moment; empty if it may land. */
    OptionalDouble stop() {
        Optional<ShipTraffic.Obstacle> below = below();
        int position = this.berth == null ? 0 : this.berth.position();
        if (position == 0 && below.isEmpty()) return OptionalDouble.empty();
        double floor = this.ship.place().getY() - this.ground.gap();
        double top = Math.max(floor, below.map(ShipTraffic.Obstacle::top).orElse(floor));
        return OptionalDouble.of(ShipTrip.hoverHeight(
                top, position, this.ship.services().models().tallest()));
    }

    /** Who stands below the ship, as of a moment ago. */
    Optional<ShipTraffic.Obstacle> below() {
        int now = this.ship.ticks();
        if (now - this.lookedAt < LOOK_INTERVAL_TICKS) return this.obstacle;
        this.lookedAt = now;
        Location place = this.ship.place();
        Location spot = place.clone().subtract(0, this.ground.gap(), 0);
        this.obstacle = this.ship
                .services()
                .traffic()
                .below(
                        spot,
                        place.getY(),
                        this.ship.model().ground(),
                        this.ship.root().getUniqueId());
        return this.obstacle;
    }
}
