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

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.vehicles.LandingQueue.Berth;
import de.datenente.cyberente.space.vehicles.ShipTrip.Phase;
import java.util.OptionalDouble;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/**
 * Flies a {@link Ship} while nobody does: down to the ground without a pilot, and to other worlds ({@link ShipTrip}). It
 * tells the {@link ShipFlight} what to do. On the region of the ship.
 */
final class ShipAutopilot {

    static final int COUNTDOWN_INTERVAL_TICKS = 20;

    /** Without an answer where to fly after this many ticks, the start is called off. */
    static final int ROUTE_TIMEOUT_TICKS = 2 * ShipTrip.WARMUP_TICKS;

    private final ShipFlight flight;
    private final ShipGround ground;
    private final ShipEffects effects;
    private final Messages messages;
    private final ShipTexts texts;
    private final ShipApproach approach;
    private final ShipRest rest;

    private Phase phase = Phase.MANUAL;
    private int phaseTicks;

    /** Where the trip goes, once the fleet has found it. */
    private @Nullable Location destination;

    /** The height in the last tick of the ascent, and for how many ticks the ship has not risen. */
    private double lastHeight;

    private int blockedTicks;

    /** Counts the starts, so that a late answer is not taken for a new trip. */
    private int trip;

    /** The ship has waited above its landing place. */
    private boolean hasWaited;

    ShipAutopilot(Ship ship, ShipFlight flight, ShipGround ground, ShipEffects effects) {
        this.flight = flight;
        this.ground = ground;
        this.effects = effects;
        this.messages = ship.services().messages();
        this.texts = ship.fleet().shipTexts();
        this.approach = new ShipApproach(ship, ground);
        this.rest = new ShipRest(ship, flight, ground, this.approach);
    }

    // region State
    Phase phase() {
        return this.phase;
    }

    boolean isManual() {
        return this.phase == Phase.MANUAL;
    }

    /** Whether the pilot can use what the ship can do: they fly, or could at any moment. */
    boolean isInHand() {
        return isManual() || this.phase == Phase.WAITING;
    }

    /** Whether any key of the pilot ends what the autopilot does. */
    boolean yieldsToKeys() {
        return this.phase == Phase.WAITING || this.phase == Phase.DESCENT && this.hasWaited;
    }

    int phaseTicks() {
        return this.phaseTicks;
    }

    /** Every tick. */
    void count() {
        this.phaseTicks++;
        this.approach.watch();
    }

    private void enter(Phase next) {
        this.phase = next;
        this.phaseTicks = 0;
    }

    /** The place the ship can leave for now, or null: it is not above the sky yet. */
    @Nullable Location departure() {
        return this.phase == Phase.ASCENT && this.ground.isAboveSky() ? this.destination : null;
    }
    // endregion

    // region Trip
    /** @return whether the ship starts; not if it is on a trip already */
    boolean start() {
        if (!isManual()) return false;
        enter(Phase.WARMUP);
        this.trip++;
        this.approach.release();
        this.destination = null;
        this.effects.sound(Sound.BLOCK_BEACON_ACTIVATE, 1.5f, 1.4f);
        return true;
    }

    /** Which start this is. */
    int trip() {
        return this.trip;
    }

    /** The fleet found the way, and a place to land for this ship. */
    void cleared(int trip, Berth berth) {
        if (this.phase != Phase.WARMUP || trip != this.trip) {
            berth.release();
            return;
        }
        this.approach.take(berth);
        Location target = berth.place();
        target.setY(target.getWorld().getMaxHeight() - ShipTrip.ARRIVE_BELOW_TOP);
        this.destination = target;
    }

    /** The ship changes the world and gives its place in the queue to whoever brings it there. */
    @Nullable Berth handOver() {
        return this.approach.handOver();
    }

    /**
     * The ship has just arrived high above another world.
     *
     * @param berth null if it had to stay in its world
     */
    void land(@Nullable Berth berth) {
        if (berth != null) this.approach.arrive(berth);
        this.hasWaited = false;
        enter(Phase.DESCENT);
    }

    /** The pilot flies by hand from now on. */
    void takeOver() {
        enter(Phase.MANUAL);
        this.approach.release();
        this.rest.end();
    }

    /** The ship is gone from here. */
    void close() {
        this.approach.release();
        this.rest.end();
    }

    /** Back to flying by hand; the ship hovers where it is. */
    void callOff(Player pilot, String messageKey) {
        takeOver();
        this.flight.stop();
        this.messages.send(pilot, messageKey);
    }

    /**
     * One tick of a trip.
     *
     * @param height where the ship is
     */
    void fly(@Nullable Player pilot, double height) {
        switch (this.phase) {
            case MANUAL -> {}
            case WARMUP -> {
                if (pilot != null) warmUp(pilot, height);
            }
            case ASCENT -> {
                if (pilot != null) ascend(pilot, height);
            }
            case DESCENT, WAITING -> descend(pilot, height);
        }
    }

    private void warmUp(Player pilot, double height) {
        this.flight.autopilot(ShipTrip.WARMUP_CLIMB);
        if (this.phaseTicks % COUNTDOWN_INTERVAL_TICKS == 1) {
            pilot.sendActionBar(this.messages.text("ufo.trip.countdown", ShipTrip.secondsLeft(this.phaseTicks)));
        }
        if (this.phaseTicks < ShipTrip.WARMUP_TICKS) return;
        if (this.destination != null) {
            enter(Phase.ASCENT);
            this.lastHeight = height;
            this.blockedTicks = 0;
            this.effects.sound(Sound.ENTITY_FIREWORK_ROCKET_LAUNCH, 1.5f, 0.6f);
        } else if (this.phaseTicks > ROUTE_TIMEOUT_TICKS) {
            callOff(pilot, this.texts.failed());
        }
    }

    private void ascend(Player pilot, double height) {
        // A roof or a cave ceiling: the ship would push against it forever
        this.blockedTicks = height - this.lastHeight < ShipTrip.BLOCKED_CLIMB ? this.blockedTicks + 1 : 0;
        this.lastHeight = height;
        if (this.blockedTicks > ShipTrip.BLOCKED_TICKS) callOff(pilot, this.texts.blocked());
        else this.flight.autopilot(ShipTrip.ascent(this.flight.climb()));
    }

    private void descend(@Nullable Player pilot, double height) {
        OptionalDouble stop = this.approach.stop();
        if (stop.isPresent()) {
            // An empty ship does not wait, see ShipRest
            if (pilot == null) takeOver();
            else hover(pilot, height - stop.getAsDouble());
            return;
        }
        if (this.phase == Phase.WAITING) enter(Phase.DESCENT);
        if (!this.ground.isLanded()) {
            this.flight.autopilot(ShipTrip.descent(this.ground.gap()));
            return;
        }
        enter(Phase.MANUAL);
        this.approach.landed();
        this.flight.stop();
        this.effects.landed();
        if (pilot != null) this.messages.send(pilot, "ufo.trip.landed");
    }

    /** @param above how far the ship is above the height where it waits */
    private void hover(Player pilot, double above) {
        boolean isThere = Math.abs(above) <= ShipTrip.LANDED_GAP;
        if (isThere) this.flight.stop();
        else this.flight.autopilot(ShipTrip.towards(above));
        if (isThere && this.phase == Phase.DESCENT) {
            this.hasWaited = true;
            enter(Phase.WAITING);
        }
        if (this.phase == Phase.WAITING && this.phaseTicks % COUNTDOWN_INTERVAL_TICKS == 0) {
            pilot.sendActionBar(this.messages.text("ufo.trip.waiting"));
        }
    }
    // endregion

    /** Nobody flies. */
    void rest() {
        if (!isManual()) takeOver();
        this.rest.tick();
    }

    /** Degrees the underside turns in this tick. */
    float spin() {
        return switch (this.phase) {
            case MANUAL, WAITING -> this.flight.spin();
            case WARMUP -> ShipTrip.warmupSpin(this.phaseTicks);
            case ASCENT, DESCENT -> ShipTrip.TRIP_SPIN;
        };
    }
}
