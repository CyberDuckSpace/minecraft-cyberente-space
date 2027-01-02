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
package de.datenente.cyberente.space.battery;

import java.util.Arrays;
import java.util.Optional;

/** What has a {@link Charge}. Which items these are is up to {@code battery.gear.Devices}. */
public enum DeviceKind {
    /** One use is a shot. */
    LASER_GUN("laser_gun", "guns.laser.name", false),
    LASER_SMG("laser_smg", "guns.smg.name", false),
    LASER_RIFLE("laser_rifle", "guns.rifle.name", false),
    /** One use is a swing, also if several blocks break. */
    MINING_DRILL("mining_drill", "mining.drill.name", false),
    MINING_LASER("mining_laser", "mining.laser.name", false),
    /** One use is a second in which it holds something. */
    GRAVITY_LASER("gravity_laser", "gravity.item.name", false),
    /** One use is a hit. */
    ENERGY_BLADE("energy_blade", "combat.energy-blade.name", true),
    /** One use is a second of flight. The item is the part of the suit it is built into. */
    JETPACK("jetpack", "suit.module.jetpack.name", true);

    private final String id;
    private final String nameKey;
    private final boolean hasDurability;

    DeviceKind(String id, String nameKey, boolean hasDurability) {
        this.id = id;
        this.nameKey = nameKey;
        this.hasDurability = hasDurability;
    }

    /** In {@code battery.json}. */
    public String id() {
        return this.id;
    }

    /** The one with this {@link #id}. */
    public static Optional<DeviceKind> find(String id) {
        return Arrays.stream(values()).filter(kind -> kind.id.equals(id)).findFirst();
    }

    /** The message with its name. */
    public String nameKey() {
        return this.nameKey;
    }

    /**
     * Whether the game itself counts how worn it is, as with every sword and armor. Then its bar shows that; the bar of all
     * others shows the battery.
     */
    public boolean hasDurability() {
        return this.hasDurability;
    }
}
