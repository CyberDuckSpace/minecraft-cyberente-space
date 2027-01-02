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
import org.bukkit.Location;
import org.bukkit.World;

/**
 * A box, both corners included.
 *
 * @param from has the smaller coordinates
 */
record Selection(BlockPos from, BlockPos to) {

    /** Along x and z, in blocks. */
    static final int LEAST = 5;

    static final int MOST = 200;

    /** Two clicks on the floor are enough for a base: this much below and above belongs to it as well. */
    private static final int BELOW = 10;

    private static final int ABOVE = 30;

    /** Any two opposite corners in the world. */
    static Selection of(World world, BlockPos one, BlockPos other) {
        return new Selection(
                new BlockPos(
                        Math.min(one.x(), other.x()),
                        Math.max(world.getMinHeight(), Math.min(one.y(), other.y()) - BELOW),
                        Math.min(one.z(), other.z())),
                new BlockPos(
                        Math.max(one.x(), other.x()),
                        Math.min(world.getMaxHeight() - 1, Math.max(one.y(), other.y()) + ABOVE),
                        Math.max(one.z(), other.z())));
    }

    int width() {
        return this.to.x() - this.from.x() + 1;
    }

    int depth() {
        return this.to.z() - this.from.z() + 1;
    }

    int height() {
        return this.to.y() - this.from.y() + 1;
    }

    boolean isSmallEnough() {
        return width() <= MOST && depth() <= MOST;
    }

    boolean isLargeEnough() {
        return width() >= LEAST && depth() >= LEAST;
    }

    boolean contains(int x, int y, int z) {
        return x >= this.from.x()
                && x <= this.to.x()
                && y >= this.from.y()
                && y <= this.to.y()
                && z >= this.from.z()
                && z <= this.to.z();
    }

    boolean contains(Location place) {
        return contains(place.getBlockX(), place.getBlockY(), place.getBlockZ());
    }
}
