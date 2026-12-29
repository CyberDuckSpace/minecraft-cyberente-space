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
import org.bukkit.block.BlockFace;

/**
 * The room for the storage near the entrance of a main station: chests for the own storage, and the one of all players. The
 * ender chest stands at the other end of the station. Stations from before have a {@link StorageCorner} instead, see
 * {@link StationMarker.Entry#hasStorageRoom}.
 *
 * @param middle of the room; its door is in the west
 * @param passage how many blocks lead to the door
 * @param enderChest its place
 * @param facing where the ender chest looks
 */
public record StorageRoom(BlockPos middle, int passage, Palette palette, BlockPos enderChest, String facing) {

    public static final int HALF = 4;
    private static final int ROOF = 5;
    private static final int WALL = HALF - 1;

    /** Beside the corridor from the garage; the ender chest in the greenhouse. */
    static final StorageRoom MOON = new StorageRoom(
            new BlockPos(StationCanvas.CORRIDOR_HALF_WIDTH + HALF, 0, StationBlueprint.HUB_RADIUS + HALF),
            0,
            Palette.MOON,
            new BlockPos(-3, 1, -StationBlueprint.GREENHOUSE_DISTANCE - 7),
            "south");

    /** Behind the door of the dome; the ender chest across from the door. */
    static final StorageRoom MARS = new StorageRoom(
            new BlockPos(PadBlueprint.DOME_RADIUS + 1 + HALF, 0, PadBlueprint.DOME_Z - 4),
            4,
            Palette.MARS,
            new BlockPos(2, 1, PadBlueprint.DOME_Z + 6),
            "north");

    /** The chests that open the own storage. */
    public List<BlockPos> ownChests() {
        return List.of(this.middle.plus(new BlockPos(-1, 1, -WALL)), this.middle.plus(new BlockPos(1, 1, -WALL)));
    }

    /** The one for all players. */
    public BlockPos stationChest() {
        return this.middle.plus(new BlockPos(WALL, 1, 0));
    }

    /** After the rooms beside it: it opens their wall. */
    public void addTo(StationCanvas canvas) {
        int x = this.middle.x();
        int z = this.middle.z();
        if (this.passage > 0) {
            canvas.corridor(x, z, BlockFace.WEST, HALF, HALF + this.passage, "smooth_quartz");
        }
        canvas.room(x, z, HALF, ROOF, "gray_concrete");
        canvas.fill(new BlockPos(x - HALF, 1, z - 1), new BlockPos(x - HALF, 3, z + 1), StationCanvas.AIR);
        furnish(new Furniture(canvas, this.middle, Turn.outwards(BlockFace.EAST), this.palette));
        canvas.set(
                this.enderChest.x(),
                this.enderChest.y(),
                this.enderChest.z(),
                "ender_chest[facing=" + this.facing + ",waterlogged=false]");
    }

    private void furnish(Furniture room) {
        room.chest(-1, -WALL, "south");
        room.chest(1, -WALL, "south");
        room.row(-1, 1, 0, 1 - WALL, this.palette.color() + "_concrete");
        room.stationChest(WALL, 0, "west");
        room.set(WALL - 1, 0, 0, "yellow_concrete");
        room.row(1, WALL, 1, WALL, "stripped_spruce_log[axis=x]");
        room.row(2, WALL, 2, WALL, "stripped_spruce_log[axis=x]");
        room.set(WALL, 1, WALL - 1, "spruce_planks");
    }

    /** Whether a place is in the room or its passage, for {@link StationRooms}. */
    boolean contains(BlockPos pos) {
        int x = pos.x() - this.middle.x();
        int z = Math.abs(pos.z() - this.middle.z());
        if (pos.y() < 0 || x > HALF) return false;
        if (x >= -HALF) return z <= HALF && pos.y() <= ROOF;
        return x >= -HALF - this.passage
                && z <= StationCanvas.CORRIDOR_HALF_WIDTH
                && pos.y() <= StationCanvas.CORRIDOR_ROOF;
    }
}
