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
package de.datenente.cyberente.space.moon.station;

import java.util.List;
import java.util.Map;
import java.util.Set;

/** A room that is or was tight. Its air leaves through holes and is back once they are closed. */
final class AirRoom {

    /** How long the air lasts with a hole. */
    static final long LASTS_MILLIS = 10_000L;

    private static final long CHECK_MILLIS = 2_000L;

    /** A hole and the block of air in front of it. */
    record Hole(BlockPos place, BlockPos inside) {}

    private final Set<BlockPos> inside;
    private final Map<BlockPos, BlockPos> walls;
    private volatile long checked;

    /** Since when the air leaves, 0 if it does not. */
    private volatile long leaking;

    private volatile List<Hole> holes = List.of();

    /** Whether it gets air from a generator, as found the last time. */
    private volatile Supply supply = Supply.UNKNOWN;

    /**
     * What was found out about the generator of a room.
     *
     * @param change the {@link RoomAir#changed change} up to which it is right
     * @param until when it has to be looked for again
     */
    record Supply(boolean found, int change, long until) {

        static final Supply UNKNOWN = new Supply(false, -1, 0);

        boolean isDue(int latestChange, long now) {
            return this.change != latestChange || now >= this.until;
        }
    }

    AirRoom(AirScan.Found found, long now) {
        this.inside = found.inside();
        this.walls = found.walls();
        this.checked = now;
    }

    Set<BlockPos> inside() {
        return this.inside;
    }

    /** The blocks around the air, also those that stand in the room. */
    Set<BlockPos> walls() {
        return this.walls.keySet();
    }

    Supply supply() {
        return this.supply;
    }

    void supply(Supply found) {
        this.supply = found;
    }

    boolean contains(BlockPos pos) {
        return this.inside.contains(pos);
    }

    /** Whether the other room took over a block of this one. */
    boolean isPartOf(AirRoom other) {
        return other.contains(this.inside.iterator().next());
    }

    boolean isDue(long now) {
        return now - this.checked >= CHECK_MILLIS;
    }

    /** It could not be checked: it stays as it is. */
    void skip(long now) {
        this.checked = now;
    }

    /** It is not tight any more. */
    void leak(AirScan.Blocks blocks, long now) {
        this.checked = now;
        if (this.leaking == 0) this.leaking = now;
        this.holes = this.walls.entrySet().stream()
                .filter(wall -> blocks.kind(wall.getKey()) == AirScan.Kind.OPEN)
                .map(wall -> new Hole(wall.getKey(), wall.getValue()))
                .toList();
    }

    List<Hole> holes() {
        return this.holes;
    }

    boolean isLeaking() {
        return this.leaking != 0;
    }

    boolean hasAir(long now) {
        return this.leaking == 0 || now - this.leaking < LASTS_MILLIS;
    }
}
