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
package de.datenente.cyberente.space.freight;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.jspecify.annotations.Nullable;

/**
 * Where a cargo box stands: the middle of its bottom.
 *
 * @param world the key of its world
 */
public record BoxPlace(String world, double x, double y, double z, float yaw) {

    /** For the database: a key of a world has no semicolon. */
    private static final String SEPARATOR = ";";

    private static final double MIDDLE = 0.5;

    public static BoxPlace of(Location place) {
        return new BoxPlace(
                place.getWorld().getKey().asString(), place.getX(), place.getY(), place.getZ(), place.getYaw());
    }

    static BoxPlace of(Crate crate) {
        return new BoxPlace(crate.world(), crate.x() + MIDDLE, crate.y(), crate.z() + MIDDLE, 0);
    }

    /** What {@link #save} has made. */
    public static BoxPlace parse(String saved) {
        String[] parts = saved.split(SEPARATOR);
        return new BoxPlace(
                parts[0],
                Double.parseDouble(parts[1]),
                Double.parseDouble(parts[2]),
                Double.parseDouble(parts[3]),
                Float.parseFloat(parts[4]));
    }

    public String save() {
        return String.join(SEPARATOR, this.world, "" + this.x, "" + this.y, "" + this.z, "" + this.yaw);
    }

    public int blockX() {
        return Location.locToBlock(this.x);
    }

    public int blockY() {
        return Location.locToBlock(this.y);
    }

    public int blockZ() {
        return Location.locToBlock(this.z);
    }

    /** Null if its world is not loaded. */
    public @Nullable Location find() {
        NamespacedKey key = NamespacedKey.fromString(this.world);
        World found = key == null ? null : Bukkit.getWorld(key);
        return found == null ? null : new Location(found, this.x, this.y, this.z, this.yaw, 0);
    }
}
