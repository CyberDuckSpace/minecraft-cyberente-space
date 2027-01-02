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
package de.datenente.cyberente.space.labels;

import java.util.Optional;
import java.util.function.Predicate;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.type.Chest;

/** Where the label of a chest is, which can be a large one. */
public final class ChestHalves {

    private ChestHalves() {}

    /**
     * In the middle over the chest, for a small one as well as for a large one. On the region of the block.
     *
     * @param isSame whether another block is the same kind of chest
     * @return empty if the other half has the label
     */
    public static Optional<Location> spot(Block block, Predicate<Block> isSame) {
        Location spot = block.getLocation().add(0.5, Label.HEIGHT, 0.5);
        if (!(block.getBlockData() instanceof Chest chest)) return Optional.of(spot);
        BlockFace other = otherHalf(chest.getType(), chest.getFacing());
        if (other == BlockFace.SELF) return Optional.of(spot);
        boolean isSecond = chest.getType() == Chest.Type.RIGHT && isSame.test(block.getRelative(other));
        if (isSecond) return Optional.empty();
        return Optional.of(spot.add(other.getDirection().multiply(0.5)));
    }

    /** {@link BlockFace#SELF} for a small one. */
    static BlockFace otherHalf(Chest.Type type, BlockFace facing) {
        return switch (type) {
            case SINGLE -> BlockFace.SELF;
            case LEFT -> clockwise(facing);
            case RIGHT -> clockwise(facing).getOppositeFace();
        };
    }

    private static BlockFace clockwise(BlockFace facing) {
        return switch (facing) {
            case NORTH -> BlockFace.EAST;
            case EAST -> BlockFace.SOUTH;
            case SOUTH -> BlockFace.WEST;
            case WEST -> BlockFace.NORTH;
            default -> throw new IllegalArgumentException("A chest does not look " + facing);
        };
    }
}
