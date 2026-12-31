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

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Finds the block of a floor that can become a charging pad, in the blueprint of whatever has a floor. */
public final class PadPlaces {

    /** So far from what it should be beside. */
    private static final int REACH = 6;

    /** Between two people, or a person and a wall, nobody could stand on it. */
    private static final int GAP = 1;

    /** Parts of names of what is in a floor for a reason, or is no full block. */
    private static final Set<String> NO_FLOOR = Set.of(
            "glass",
            "lantern",
            "lamp",
            "shroomlight",
            "froglight",
            "glowstone",
            "farmland",
            "water",
            "slab",
            "stairs",
            "path",
            "grate",
            "trapdoor");

    private PadPlaces() {}

    /**
     * The nearest one comes first.
     *
     * @param blocks the blueprint, with air where nothing is
     * @param beside the feet of somebody who stands where the pad should be near
     * @param taken places nobody else can stand at, and blocks of the floor that are still needed
     * @return blocks of the floor
     */
    public static List<BlockPos> near(Map<BlockPos, String> blocks, BlockPos beside, Collection<BlockPos> taken) {
        BlockPos floor = beside.up(-1);
        Comparator<BlockPos> order = Comparator.comparingInt(pos -> distance(pos, floor));
        return blocks.entrySet().stream()
                .filter(block -> block.getKey().y() == floor.y() && isFloor(block.getValue()))
                .map(Map.Entry::getKey)
                .filter(pos -> distance(pos, floor) <= REACH * REACH)
                .filter(pos -> isOpen(blocks, pos))
                .filter(pos -> taken.stream().noneMatch(other -> isBeside(pos, other)))
                .sorted(order.thenComparingInt(BlockPos::x).thenComparingInt(BlockPos::z))
                .toList();
    }

    private static boolean isFloor(String block) {
        return !StationCanvas.AIR.equals(block) && NO_FLOOR.stream().noneMatch(block::contains);
    }

    /** Room for a player, also on all sides. */
    private static boolean isOpen(Map<BlockPos, String> blocks, BlockPos floor) {
        for (int x = -GAP; x <= GAP; x++) {
            for (int z = -GAP; z <= GAP; z++) {
                BlockPos feet = floor.plus(new BlockPos(x, 1, z));
                if (!isAir(blocks, feet) || !isAir(blocks, feet.up(1))) return false;
            }
        }
        return true;
    }

    private static boolean isAir(Map<BlockPos, String> blocks, BlockPos pos) {
        return StationCanvas.AIR.equals(blocks.getOrDefault(pos, StationCanvas.AIR));
    }

    private static boolean isBeside(BlockPos pos, BlockPos other) {
        return Math.abs(pos.x() - other.x()) <= GAP && Math.abs(pos.z() - other.z()) <= GAP;
    }

    private static int distance(BlockPos one, BlockPos other) {
        int x = one.x() - other.x();
        int z = one.z() - other.z();
        return x * x + z * z;
    }
}
