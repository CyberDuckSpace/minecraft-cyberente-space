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

/**
 * The chests and the ender chest for the storage of the players in a station from before the {@link StorageRoom}, relative to
 * its middle and floor. They stand
 * on free floor, so finished stations from before get them as well ({@link StationStorage}).
 *
 * @param chests with their direction; the starter chest of the moon station is one more
 * @param enderChests places for the ender chest, the best first; only one is used
 * @param facing where the ender chest looks at each place
 */
record StorageCorner(Map<BlockPos, String> chests, List<BlockPos> enderChests, String facing) {

    /** Along the south wall of the quarters. */
    static final StorageCorner MOON = new StorageCorner(
            Map.of(new BlockPos(-33, 1, 7), chest("north"), new BlockPos(-31, 1, 7), chest("north")),
            List.of(new BlockPos(-29, 1, 7), new BlockPos(-27, 1, 7), new BlockPos(-35, 1, 7)),
            "north");

    /** In the dome, between the furnaces and between the beds. */
    static final StorageCorner MARS = new StorageCorner(
            Map.of(
                    new BlockPos(6, 1, PadBlueprint.DOME_Z - 1),
                    chest("west"),
                    new BlockPos(-6, 1, PadBlueprint.DOME_Z),
                    chest("east")),
            List.of(
                    new BlockPos(6, 1, PadBlueprint.DOME_Z + 1),
                    new BlockPos(5, 1, PadBlueprint.DOME_Z + 3),
                    new BlockPos(5, 1, PadBlueprint.DOME_Z - 3)),
            "west");

    private static String chest(String facing) {
        return "chest[facing=" + facing + ",type=single,waterlogged=false]";
    }

    String enderChest() {
        return "ender_chest[facing=" + this.facing + ",waterlogged=false]";
    }

    /** As in the last stations without a room. */
    void addTo(StationCanvas canvas) {
        this.chests.forEach((pos, chest) -> canvas.set(pos.x(), pos.y(), pos.z(), chest));
        BlockPos ender = this.enderChests.getFirst();
        canvas.set(ender.x(), ender.y(), ender.z(), enderChest());
    }
}
