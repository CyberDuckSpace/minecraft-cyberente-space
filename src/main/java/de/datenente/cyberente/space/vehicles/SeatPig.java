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

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Pig;

/** What players sit on in everything that moves: an invisible pig, so Java and Bedrock both show somebody who rides. */
public final class SeatPig {

    /** Height of the passenger seat of a baby pig: vanilla pig 0.86875 × baby scale 0.5. */
    private static final double BABY_PIG_PASSENGER_HEIGHT = 0.86875 * 0.5;
    /**
     * The driver sits this much higher than on a plain baby pig. Done by scaling the seat pig, the
     * passenger seat grows with it; the model is moved down by the same amount.
     */
    private static final double SEAT_RAISE = 0.2;

    private static final double SEAT_SCALE = 1.0 + SEAT_RAISE / BABY_PIG_PASSENGER_HEIGHT;
    /**
     * Passenger height of the scaled seat: the displays ride there, the model is moved down by it
     * so its wheels touch the ground. Computed, not measured: right after mounting, the server
     * still reports the spawn position of the displays, a measurement gave 0 and lifted the
     * model by the whole seat height (the car floated, the driver sat too low in it).
     */
    public static final double PASSENGER_HEIGHT = BABY_PIG_PASSENGER_HEIGHT * SEAT_SCALE;

    private SeatPig() {}

    /**
     * An invisible baby pig as seat: the driver's seat carries the car, the passenger seats follow it. Not
     * setAI(false): mobs without AI are not moved at all (no travel, velocity and gravity are ignored), the car would
     * stand still. Unaware mobs keep their physics, they only run no goals of their own.
     *
     * @param step how high it climbs without jumping (blocks)
     */
    public static Pig spawn(World world, Location location, double step) {
        return world.spawn(location, Pig.class, pig -> {
            pig.setBaby();
            pig.setAgeLock(true);
            pig.setAware(false);
            pig.setSilent(true);
            pig.setInvulnerable(true);
            pig.setInvisible(true);
            pig.setCollidable(false);
            pig.setPersistent(false);
            // Does not count as an animal, or a car park would keep animals from spawning
            pig.setRemoveWhenFarAway(false);
            AttributeInstance stepHeight = pig.getAttribute(Attribute.STEP_HEIGHT);
            if (stepHeight != null) stepHeight.setBaseValue(step);
            AttributeInstance scale = pig.getAttribute(Attribute.SCALE);
            if (scale != null) scale.setBaseValue(SEAT_SCALE);
        });
    }
}
