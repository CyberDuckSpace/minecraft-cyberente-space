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

import de.datenente.cyberente.space.vehicles.ShipTrip.Phase;
import java.util.List;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Pig;
import org.bukkit.util.Vector;
import org.joml.Vector3f;

/** What players see and hear of a flying {@link Ship}. On its region. */
final class ShipEffects {

    static final int HUM_INTERVAL_TICKS = 40;

    /** The light below the ship during the warm-up reaches this far down. */
    static final int BEAM_LENGTH = 6;

    /** Slower than this part of its top speed the engines have no fire. */
    static final double FIRE_SPEED = 0.25;

    /** The roar of a plane is this long. */
    static final int ENGINE_INTERVAL_TICKS = 20;

    /**
     * Players see the ship where it was this many ticks ago, but particles at once. Without that the fire of a fast ship
     * appears in front of it and flies through the view of the pilot.
     */
    static final int SEEN_LATER_TICKS = 4;

    /** Blocks per tick the fire flies backwards. */
    private static final double FIRE_JET = 0.15;

    private final Pig seat;
    private final List<Vector3f> engines;
    private final boolean isPlane;

    ShipEffects(Pig seat, List<Vector3f> engines, boolean isPlane) {
        this.isPlane = isPlane;
        this.seat = seat;
        this.engines = engines;
    }

    void sound(Sound sound, float volume, float pitch) {
        Location location = this.seat.getLocation();
        location.getWorld().playSound(location, sound, volume, pitch);
    }

    void show(Phase phase, int phaseTicks, int ticks, boolean isFlown, ShipFlight flight) {
        Location below = this.seat.getLocation().add(0, 0.2, 0);
        World world = below.getWorld();
        switch (phase) {
            case MANUAL, WAITING -> {
                if (!isFlown) return;
                if (this.isPlane) roar(ticks, flight);
                else if (ticks % HUM_INTERVAL_TICKS == 0) sound(Sound.BLOCK_BEACON_AMBIENT, 0.6f, 1.6f);
                if (ticks % 2 == 0 && flight.speed() > flight.maxSpeed() * FIRE_SPEED) fire(flight);
            }
            case WARMUP -> {
                // A beam of light that grows towards the ground
                int length = Math.max(1, BEAM_LENGTH * phaseTicks / ShipTrip.WARMUP_TICKS);
                for (int step = 0; step < length; step++) {
                    world.spawnParticle(Particle.END_ROD, below.clone().subtract(0, step, 0), 2, 0.5, 0.2, 0.5, 0);
                }
            }
            case ASCENT -> {
                below.subtract(0, Math.max(0, flight.climb()) * SEEN_LATER_TICKS, 0);
                world.spawnParticle(Particle.FIREWORK, below, 12, 0.8, 0.3, 0.8, 0.05);
                world.spawnParticle(Particle.END_ROD, below, 4, 0.6, 0.6, 0.6, 0.02);
            }
            case DESCENT -> world.spawnParticle(Particle.END_ROD, below, 3, 0.9, 0.1, 0.9, 0.01);
        }
    }

    /** Louder and higher the faster it flies. */
    private void roar(int ticks, ShipFlight flight) {
        if (ticks % ENGINE_INTERVAL_TICKS != 0) return;
        float speed = (float) (Math.abs(flight.speed()) / flight.maxSpeed());
        sound(Sound.ENTITY_MINECART_RIDING, 0.25f + 0.35f * speed, 0.6f + 1.1f * speed);
    }

    /** The engines are switched on. */
    void start() {
        if (this.isPlane) sound(Sound.BLOCK_BLASTFURNACE_FIRE_CRACKLE, 1f, 0.6f);
        else sound(Sound.BLOCK_BEACON_POWER_SELECT, 1f, 1.5f);
    }

    private void fire(ShipFlight flight) {
        float yaw = flight.yaw();
        Location place = this.seat.getLocation().add(behind(flight));
        Vector jet = CarBody.offset(yaw, 0, -1);
        for (Vector3f engine : this.engines) {
            Vector offset = CarBody.offset(yaw, engine.x, engine.z);
            Location nozzle = place.clone().add(offset).add(0, engine.y, 0);
            // With an amount of 0 the offsets are the direction
            place.getWorld().spawnParticle(Particle.FLAME, nozzle, 0, jet.getX(), 0, jet.getZ(), FIRE_JET);
        }
    }

    /** From where the ship is to where players see it. */
    static Vector behind(ShipFlight flight) {
        return CarBody.offset(flight.yaw(), 0, (float) -flight.speed())
                .setY(-flight.climb())
                .multiply(SEEN_LATER_TICKS);
    }

    void landed() {
        Location location = this.seat.getLocation();
        location.getWorld().spawnParticle(Particle.POOF, location, 40, 1.5, 0.1, 1.5, 0.05);
        sound(Sound.BLOCK_BEACON_DEACTIVATE, 1.2f, 1.2f);
    }
}
