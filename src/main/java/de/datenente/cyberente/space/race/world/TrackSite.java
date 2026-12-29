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
package de.datenente.cyberente.space.race.world;

import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.race.track.Point;
import de.datenente.cyberente.space.race.track.Spot;
import org.bukkit.Location;
import org.bukkit.World;

/**
 * A place in the race world where one track fits: they lie in a row, too far apart to see each other.
 *
 * @param index the first one is 0
 */
public record TrackSite(World world, int index) {

    /** A whole number of chunks, and more than the largest track with the view distance on both sides. */
    static final int DISTANCE = 1024;

    static final int FLOOR_Y = 80;

    /** So far below the lowest road somebody has fallen off. */
    private static final int FALL_DEPTH = 6;

    BlockPos inWorld(BlockPos relative) {
        return relative.plus(new BlockPos(this.index * DISTANCE, FLOOR_Y, 0));
    }

    public Location place(Spot spot) {
        return new Location(
                this.world,
                spot.at().x() + this.index * DISTANCE,
                FLOOR_Y + spot.y(),
                spot.at().z(),
                spot.yaw(),
                0f);
    }

    /** Where somebody is on the track, seen from above. */
    public Point point(Location place) {
        return new Point(place.getX() - this.index * DISTANCE, place.getZ());
    }

    public boolean isBelow(Location place) {
        return place.getY() < FLOOR_Y - FALL_DEPTH;
    }
}
