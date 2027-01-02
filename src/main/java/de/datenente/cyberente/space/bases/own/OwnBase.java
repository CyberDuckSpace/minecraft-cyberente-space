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
package de.datenente.cyberente.space.bases.own;

import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.moon.station.StationZone;
import java.util.Locale;
import java.util.regex.Pattern;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;

/**
 * A base an admin has made with {@code /bases admin create}: a protected part of the world with a name.
 *
 * @param id of its warp and, with the world, of its storage. It stays the same with another name
 * @param from the corner with the smaller coordinates
 * @param to the opposite corner, included
 */
public record OwnBase(String id, String name, BlockPos from, BlockPos to, Arrival arrival, boolean hasWarp) {

    private static final String PREFIX = "own_";

    /** With the prefix it fits into a warp. */
    private static final Pattern WORD = Pattern.compile("[a-z0-9][a-z0-9_-]{1,23}");

    /** Where visitors arrive. */
    public record Arrival(double x, double y, double z, float yaw) {

        static Arrival of(Location place) {
            return new Arrival(place.getX(), place.getY(), place.getZ(), place.getYaw());
        }
    }

    // region Names
    /** What players type for a name: small letters without spaces and umlauts. */
    public static String word(String name) {
        return name.strip()
                .toLowerCase(Locale.ROOT)
                .replace("ä", "ae")
                .replace("ö", "oe")
                .replace("ü", "ue")
                .replace("ß", "ss")
                .replaceAll("\\s+", "_");
    }

    static boolean isValid(String name) {
        return WORD.matcher(word(name)).matches();
    }

    static String id(String word) {
        return PREFIX + word;
    }

    /** Whether it is the id of one of these, also if the base is not there any more. */
    public static boolean isOne(String id) {
        return id.startsWith(PREFIX);
    }

    /** The name it once had, for a base that is gone. */
    public static String oldName(String id) {
        String word = id.substring(PREFIX.length()).replace('_', ' ');
        return word.substring(0, 1).toUpperCase(Locale.ROOT) + word.substring(1);
    }

    public String word() {
        return word(this.name);
    }
    // endregion

    OwnBase named(String other) {
        return new OwnBase(this.id, other, this.from, this.to, this.arrival, this.hasWarp);
    }

    OwnBase in(Selection area, Arrival at) {
        return new OwnBase(this.id, this.name, area.from(), area.to(), at, this.hasWarp);
    }

    OwnBase withWarp(Arrival at) {
        return new OwnBase(this.id, this.name, this.from, this.to, at, true);
    }

    OwnBase withoutWarp() {
        return new OwnBase(this.id, this.name, this.from, this.to, this.arrival, false);
    }

    public Location place(World world) {
        return new Location(world, this.arrival.x(), this.arrival.y(), this.arrival.z(), this.arrival.yaw(), 0);
    }

    public boolean contains(Block block) {
        return new Selection(this.from, this.to).contains(block.getX(), block.getY(), block.getZ());
    }

    public StationZone.Building building() {
        return StationZone.Building.area(this.from, this.to);
    }
}
