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
package de.datenente.cyberente.space.vehicles;

import de.datenente.cyberente.space.vehicles.LandingQueue.Berth;
import java.util.OptionalDouble;
import org.bukkit.Location;
import org.bukkit.util.Vector;
import org.jspecify.annotations.Nullable;

/**
 * A {@link Ship} without a pilot: it sinks to the ground, but not onto another vehicle or a player. Then it looks for free
 * ground beside them and flies there. On the region of the ship.
 */
final class ShipRest {

    /** A ship without pilot looks this often whether it still stands on something. */
    static final int STANDING_INTERVAL_TICKS = 20;

    /** Players below have this long to step aside. */
    static final int PATIENCE_TICKS = 100;

    /** Without free ground it looks again after this time. */
    static final int SEARCH_INTERVAL_TICKS = 100;

    /** An empty ship hovers this long over the void before it lands at the spawn. */
    private static final int VOID_WAIT_TICKS = 100;

    private static final int NEVER = -1;

    /** Blocks per tick to the side. */
    static final double GLIDE_SPEED = 0.3;

    /** Slower than this it has flown against something. */
    private static final double STUCK_SPEED = 0.05;

    private final Ship ship;
    private final ShipFlight flight;
    private final ShipGround ground;
    private final ShipApproach approach;

    /** The free ground it flies to. */
    private @Nullable Berth goal;

    private boolean isSearching;
    private int searchedAt = -SEARCH_INTERVAL_TICKS;

    /** Since when somebody is in the way. */
    private int blockedSince = NEVER;

    /** Since when the ship hovers empty over the void. */
    private int overVoidSince = NEVER;

    private @Nullable Location before;

    ShipRest(Ship ship, ShipFlight flight, ShipGround ground, ShipApproach approach) {
        this.ship = ship;
        this.flight = flight;
        this.ground = ground;
        this.approach = approach;
    }

    void tick() {
        if (this.ground.isStanding()) {
            stand();
            return;
        }
        if (this.goal != null && glide(this.goal.place())) return;
        // Over the void the ship hovers, or it would be out of reach; empty it soon lands at the spawn
        if (this.ground.isOverVoid()) {
            this.flight.stop();
            waitOverVoid();
            return;
        }
        this.overVoidSince = NEVER;
        OptionalDouble stop = this.approach.stop();
        if (stop.isEmpty()) {
            this.blockedSince = NEVER;
            this.flight.autopilot(ShipTrip.descent(this.ground.gap()));
            return;
        }
        double above = this.ship.place().getY() - stop.getAsDouble();
        // Close above somebody it does not rise any more, it goes aside
        if (above > ShipTrip.LANDED_GAP) this.flight.autopilot(ShipTrip.towards(above));
        else waitOrSearch();
    }

    private void waitOverVoid() {
        int now = this.ship.ticks();
        if (this.overVoidSince == NEVER || !this.ship.riders().isEmpty()) this.overVoidSince = now;
        if (now - this.overVoidSince < VOID_WAIT_TICKS) return;
        this.overVoidSince = now;
        this.ship
                .fleet()
                .bringHome(
                        this.ship,
                        () -> !this.ship.isRemoved() && this.ship.riders().isEmpty() && this.ground.isOverVoid(),
                        this.ship.lastPilot().stream().toList());
    }

    /** Pushes against the ground now and then: if that is gone, the ship is no longer standing in the next tick. */
    private void stand() {
        end();
        if (this.ship.ticks() % STANDING_INTERVAL_TICKS == 0) this.flight.autopilot(-ShipTrip.MIN_DESCENT);
        else this.flight.stop();
    }

    /** Somebody flies again, or the ship is gone. */
    void end() {
        if (this.goal != null) this.goal.release();
        this.goal = null;
        this.before = null;
        this.blockedSince = NEVER;
    }

    private void waitOrSearch() {
        this.flight.stop();
        int now = this.ship.ticks();
        if (this.blockedSince == NEVER) this.blockedSince = now;
        boolean isVehicle =
                this.approach.below().map(ShipTraffic.Obstacle::isVehicle).orElse(false);
        if (!isVehicle && now - this.blockedSince < PATIENCE_TICKS) return;
        if (this.isSearching || now - this.searchedAt < SEARCH_INTERVAL_TICKS) return;
        end();
        this.isSearching = true;
        this.searchedAt = now;
        this.ship.fleet().findRefuge(this.ship, this.approach.places(), this::found);
    }

    /** @param refuge null if there is none */
    private void found(@Nullable Berth refuge) {
        this.isSearching = false;
        if (refuge == null) return;
        if (this.ship.isRemoved() || this.ship.driver() != null) {
            refuge.release();
            return;
        }
        end();
        this.goal = refuge;
    }

    /** @return false if it is above the goal */
    private boolean glide(Location target) {
        Location place = this.ship.place();
        Vector way = target.toVector().subtract(place.toVector()).setY(0);
        double distance = way.length();
        if (distance < GLIDE_SPEED) {
            this.before = null;
            return false;
        }
        // Against a wall: over it
        boolean isStuck = this.before != null && this.before.distance(place) < STUCK_SPEED;
        this.before = place;
        this.flight.glide(way.multiply(GLIDE_SPEED / distance), isStuck ? GLIDE_SPEED : 0);
        return true;
    }
}
