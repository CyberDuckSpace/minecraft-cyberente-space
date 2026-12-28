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

import de.datenente.cyberente.space.moon.air.AirBlock;
import java.util.Locale;
import java.util.Map;
import org.bukkit.block.BlockFace;

/**
 * A wing of a main station: behind an iron door a dome with a garden, and a room on each of its three other sides. Relative
 * to the middle of the door and the floor; the station lies in the west. Pure data without a world.
 *
 * <pre>
 *            north
 *              |
 *   door --- dome --- end
 *              |
 *            south
 * </pre>
 */
final class WingBlueprint {

    /** From the door to the middle of the dome. */
    static final int DOME_X = 14;

    static final int DOME_RADIUS = 10;

    /** From the middle of the dome to the middles of the rooms. */
    static final int ROOM_DISTANCE = 20;

    /** From the door to the outer walls of the rooms at the sides and at the end. */
    static final int SIDE_REACH = ROOM_DISTANCE + RoomStyle.HALF;

    static final int LENGTH = DOME_X + SIDE_REACH;

    private static final String DUCT = AirBlock.DUCT.name().toLowerCase(Locale.ROOT);
    private static final String FLOOR = "smooth_quartz";
    private static final int PILLAR = 5;

    /** The ducts lie beside the middle of the way: there are the lamps. */
    static final int BESIDE = 1;

    /** How the wall with the door looks. */
    enum Gate {
        ROOM(0),
        /** The shell of a dome is thicker near the floor. */
        DOME(1);

        private final int depth;

        Gate(int depth) {
            this.depth = depth;
        }
    }

    /** What the three rooms are for. */
    record Rooms(RoomStyle north, RoomStyle end, RoomStyle south) {}

    private WingBlueprint() {}

    /** All blocks, also the new door in the wall of the station and a free place in front of it. */
    static Map<BlockPos, String> create(Gate gate, Rooms rooms, Palette palette) {
        StationCanvas canvas = new StationCanvas();
        canvas.dome(DOME_X, 0, DOME_RADIUS, FLOOR);
        room(canvas, rooms.north(), BlockFace.NORTH, palette);
        room(canvas, rooms.end(), BlockFace.EAST, palette);
        room(canvas, rooms.south(), BlockFace.SOUTH, palette);
        canvas.corridor(DOME_X, 0, BlockFace.WEST, DOME_RADIUS - 1, DOME_X + gate.depth, FLOOR);
        // Room to walk in front of the door
        int front = -gate.depth - 1;
        canvas.fill(new BlockPos(front - gate.depth, 1, -1), new BlockPos(front, 3, 1), StationCanvas.AIR);
        canvas.airlock(0);
        garden(canvas);
        ducts(canvas);
        canvas.foundation(palette.ground());
        return canvas.blocks();
    }

    private static void room(StationCanvas canvas, RoomStyle style, BlockFace side, Palette palette) {
        BlockPos middle = new BlockPos(DOME_X + side.getModX() * ROOM_DISTANCE, 0, side.getModZ() * ROOM_DISTANCE);
        canvas.room(middle.x(), middle.z(), RoomStyle.HALF, RoomStyle.ROOF, style.floor());
        style.furnish(new Furniture(canvas, middle, Turn.outwards(side), palette));
        canvas.corridor(DOME_X, 0, side, DOME_RADIUS - 1, ROOM_DISTANCE - RoomStyle.HALF, FLOOR);
    }

    /** A bed of moss in the middle, benches and pillars around it. */
    private static void garden(StationCanvas canvas) {
        canvas.fill(new BlockPos(DOME_X - 1, 1, -1), new BlockPos(DOME_X + 1, 1, 1), "moss_block");
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                boolean middle = x == 0 && z == 0;
                canvas.set(DOME_X + x, 2, z, middle ? "flowering_azalea" : (x + z) % 2 == 0 ? "fern" : "azure_bluet");
            }
        }
        Furniture dome = new Furniture(
                canvas, new BlockPos(DOME_X, 0, 0), new Turn(BlockFace.EAST, BlockFace.SOUTH), Palette.MOON);
        for (int side : new int[] {-1, 1}) {
            for (int x = 2; x <= 3; x++) {
                dome.seat(side * x, -4, "north");
                dome.seat(side * x, 4, "south");
            }
            for (int z : new int[] {-PILLAR, PILLAR}) {
                canvas.fill(
                        new BlockPos(DOME_X + side * PILLAR, 1, z),
                        new BlockPos(DOME_X + side * PILLAR, 4, z),
                        "quartz_pillar[axis=y]");
                canvas.set(DOME_X + side * PILLAR, 5, z, StationCanvas.LAMP);
            }
        }
    }

    /** From the floor of the station into the room at the end, and across into the other two. */
    private static void ducts(StationCanvas canvas) {
        for (int x = -1; x <= DOME_X + ROOM_DISTANCE; x++) canvas.set(x, 0, BESIDE, DUCT);
        for (int z = -ROOM_DISTANCE; z <= ROOM_DISTANCE; z++) canvas.set(DOME_X + BESIDE, 0, z, DUCT);
    }
}
