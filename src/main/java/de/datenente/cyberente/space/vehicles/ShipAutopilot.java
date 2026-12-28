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
import de.datenente.cyberente.space.vehicles.ShipTrip.Phase;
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

    /** A ship without pilot looks this often whether it still stands on something. */
    static final int STANDING_INTERVAL_TICKS = 20;

    private final ShipFlight flight;
    private final ShipGround ground;
    private final ShipEffects effects;
    private final Messages messages;
    private final ShipTexts texts;

    private Phase phase = Phase.MANUAL;
    private int phaseTicks;

    /** Where the trip goes, once the fleet has found it. */
    private @Nullable Location destination;

    /** The height in the last tick of the ascent, and for how many ticks the ship has not risen. */
    private double lastHeight;

    private int blockedTicks;

    ShipAutopilot(ShipFlight flight, ShipGround ground, ShipEffects effects, Messages messages, ShipTexts texts) {
        this.flight = flight;
        this.ground = ground;
        this.effects = effects;
        this.messages = messages;
        this.texts = texts;
    }

    // region State
    Phase phase() {
        return this.phase;
    }

    boolean isManual() {
        return this.phase == Phase.MANUAL;
    }

    int phaseTicks() {
        return this.phaseTicks;
    }

    void count() {
        this.phaseTicks++;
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
        this.destination = null;
        this.effects.sound(Sound.BLOCK_BEACON_ACTIVATE, 1.5f, 1.4f);
        return true;
    }

    /** The fleet found the way. */
    void cleared(Location target) {
        if (this.phase == Phase.WARMUP) this.destination = target;
    }

    /** The ship has just arrived high above another world. */
    void land() {
        enter(Phase.DESCENT);
    }

    /** Back to flying by hand; the ship hovers where it is. */
    void callOff(Player pilot, String messageKey) {
        enter(Phase.MANUAL);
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
            case DESCENT -> descend(pilot);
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

    private void descend(@Nullable Player pilot) {
        if (!this.ground.isLanded()) {
            this.flight.autopilot(ShipTrip.descent(this.ground.gap()));
            return;
        }
        enter(Phase.MANUAL);
        this.flight.stop();
        this.effects.landed();
        if (pilot != null) this.messages.send(pilot, "ufo.trip.landed");
    }
    // endregion

    /** Nobody flies: down to the ground. Over the void the ship hovers, or it would be out of reach. */
    void rest(int ticks) {
        if (!isManual()) enter(Phase.MANUAL);
        if (this.ground.isOverVoid()) this.flight.stop();
        else if (!this.ground.isStanding()) this.flight.autopilot(ShipTrip.descent(this.ground.gap()));
        // Pushes against the ground: if that is gone, the ship is no longer standing in the next tick
        else if (ticks % STANDING_INTERVAL_TICKS == 0) this.flight.autopilot(-ShipTrip.MIN_DESCENT);
        else this.flight.stop();
    }

    /** Degrees the underside turns in this tick. */
    float spin() {
        return switch (this.phase) {
            case MANUAL -> this.flight.spin();
            case WARMUP -> ShipTrip.warmupSpin(this.phaseTicks);
            case ASCENT, DESCENT -> ShipTrip.TRIP_SPIN;
        };
    }
}
