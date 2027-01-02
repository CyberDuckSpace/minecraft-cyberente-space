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
package de.datenente.cyberente.space.planets;

import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.moon.station.StationCanvas;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.bukkit.block.BlockFace;
import org.jspecify.annotations.Nullable;

/**
 * The blueprint of a station: what is built and where everybody has a place. Relative to its middle and floor.
 *
 * @param landing where ships come down, the best first; none if no ship can land
 * @param arrival where players appear
 * @param portal where players appear who come through the portal; null without one
 * @param leader where the mission leader stands; null without one
 * @param shop where Nova stands
 * @param buyer where Vega stands
 * @param benches where the suit bench can stand and where its front looks, the best first
 */
public record PlanetBase(
        Map<BlockPos, String> blocks,
        List<BlockPos> landing,
        Spot arrival,
        @Nullable Spot portal,
        @Nullable Spot leader,
        Spot shop,
        Spot buyer,
        List<Spot> benches) {

    /**
     * A place for somebody.
     *
     * @param feet the block above the floor
     * @param yaw where they look: 0 is south, 90 is west
     */
    public record Spot(BlockPos feet, float yaw) {

        /** This place, then the ones beside it: for what stands against a wall. */
        static List<Spot> row(BlockPos middle, BlockPos step, float yaw) {
            BlockPos back = new BlockPos(-step.x(), -step.y(), -step.z());
            return Stream.of(middle, middle.plus(step), middle.plus(back))
                    .map(feet -> new Spot(feet, yaw))
                    .toList();
        }

        /** The side of the block to which they look. */
        public BlockFace look() {
            return switch (Math.floorMod(Math.round(this.yaw / 90), 4)) {
                case 1 -> BlockFace.WEST;
                case 2 -> BlockFace.NORTH;
                case 3 -> BlockFace.EAST;
                default -> BlockFace.SOUTH;
            };
        }
    }

    /** Whether a place is in one of its rooms. */
    boolean isInside(BlockPos pos) {
        return StationCanvas.AIR.equals(this.blocks.get(pos));
    }
}
