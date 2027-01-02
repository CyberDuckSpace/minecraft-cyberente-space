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
package de.datenente.cyberente.space.lobby;

import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.moon.station.StationCanvas;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.bukkit.block.BlockFace;
import org.bukkit.util.Vector;

/**
 * A hall under a smaller glass dome in one of the corners between the ring and the {@link OuterRingBlueprint}, with a door to each
 * of them. What is in it is set in places relative to its middle, and mirrored: -X and -Z always lead to the ring, +X and +Z
 * outwards, whatever the corner.
 *
 * <pre>
 *   ring
 *     '-door-,-----------,
 *            |           |  +X
 *            |   middle  |
 *            '-----------+-door- outer ring
 *                 +Z
 * </pre>
 */
final class Hall {

    /** From the middle of the lobby, in both directions. */
    static final int DISTANCE = 32;

    static final int RADIUS = 11;

    /** The colored ring in the floor. */
    static final int CIRCLE = 6;

    static final String FLOOR = "smooth_quartz";
    static final String PILLAR = "quartz_pillar[axis=y]";
    static final String LANTERN = "lantern[hanging=false,waterlogged=false]";

    private static final String KEEL = "gray_concrete";
    private static final int KEEL_LAYERS = 3;
    private static final int KEEL_STEP = 3;

    private static final int DOOR_HEIGHT = 3;

    /** How far to the side of the diagonal the doors are open. */
    private static final int WIDE_DOOR = 2;

    private static final int NARROW_DOOR = 1;

    /** From the middle of the hall to the outer corner of the block above the door, in both directions. */
    private static final double NAME_CORNER = 7.5;

    /** Between the lamps. */
    private static final double NAME_WIDTH = 2.7;

    /** Half the width of the way to the outer ring, rails included. */
    private static final int WAY = 2;

    /** The color of the glass starts here. */
    private static final int CAP = 8;

    private final int directionX;
    private final int directionZ;
    private final String color;
    private final StationCanvas canvas = new StationCanvas();
    private final List<LobbyText> texts = new ArrayList<>();

    /**
     * @param directionX -1 or 1: west or east
     * @param directionZ -1 or 1: north or south
     * @param color of the hall, as in the names of the blocks
     */
    Hall(int directionX, int directionZ, String color) {
        this.directionX = directionX;
        this.directionZ = directionZ;
        this.color = color;
        dome();
        keel();
        way();
        pattern();
        doors();
    }

    // region Places
    /** In the lobby. */
    BlockPos at(int x, int y, int z) {
        return at(this.directionX, this.directionZ, x, y, z);
    }

    static BlockPos at(int directionX, int directionZ, int x, int y, int z) {
        return new BlockPos(directionX * (DISTANCE + x), y, directionZ * (DISTANCE + z));
    }

    void set(int x, int y, int z, String block) {
        BlockPos pos = at(x, y, z);
        this.canvas.set(pos.x(), pos.y(), pos.z(), block);
    }

    /** In the floor; the lamps stay. */
    void floor(int x, int z, String block) {
        set(x, 0, z, StationCanvas.withLamps(x, z, block));
    }

    /** The direction of a block, seen from the corner: one of the two numbers is 0. */
    String facing(int x, int z) {
        if (x != 0) return x * this.directionX > 0 ? "east" : "west";
        return z * this.directionZ > 0 ? "south" : "north";
    }

    private BlockFace face(int x, int z) {
        return BlockFace.valueOf(facing(x, z).toUpperCase(Locale.ROOT));
    }

    /**
     * On the wall behind a block.
     *
     * @param x the direction it looks to, like in {@link #facing}
     * @param width of the wall, in blocks
     */
    void text(BlockPos pos, int x, int z, double width, String key) {
        this.texts.add(LobbyText.on(pos, face(x, z), width, key));
    }

    /** Above the door to the ring: across the corners of the dome, between the two lamps. */
    void name(String key) {
        int y = DOOR_HEIGHT + 1;
        List<LobbyText.OldSign> signs = List.of(
                new LobbyText.OldSign(at(-8, y, -7), face(-1, 0)), new LobbyText.OldSign(at(-7, y, -8), face(0, -1)));
        Vector corner = new Vector(
                this.directionX * (DISTANCE - NAME_CORNER) + 0.5,
                y + 0.5,
                this.directionZ * (DISTANCE - NAME_CORNER) + 0.5);
        BlockFace facing = this.directionX > 0
                ? this.directionZ > 0 ? BlockFace.NORTH_WEST : BlockFace.SOUTH_WEST
                : this.directionZ > 0 ? BlockFace.NORTH_EAST : BlockFace.SOUTH_EAST;
        this.texts.add(new LobbyText(key, corner, facing, NAME_WIDTH, LobbyText.ONE_BLOCK, signs));
    }
    // endregion

    // region Furniture
    /** One of the two sides of the hall: how far out and how far to the side. */
    @FunctionalInterface
    interface Side {
        void set(int out, int side, int y, String block);
    }

    Side alongX() {
        return (out, side, y, block) -> set(out, y, side, block);
    }

    Side alongZ() {
        return (out, side, y, block) -> set(side, y, out, block);
    }

    /** Plants between two benches, at the walls beside the door to the ring. */
    void lounges() {
        lounge(alongX(), facing(-1, 0));
        lounge(alongZ(), facing(0, -1));
    }

    private static void lounge(Side wall, String back) {
        int out = -9;
        for (int side = -1; side <= 1; side++) {
            wall.set(out, side, 1, "chiseled_quartz_block");
            wall.set(
                    out,
                    side,
                    2,
                    side == 0 ? "flowering_azalea_leaves[persistent=true]" : "azalea_leaves[persistent=true]");
        }
        for (int side : new int[] {-3, -2, 2, 3}) {
            wall.set(out, side, 1, "smooth_quartz_stairs[facing=" + back + "]");
        }
    }

    LobbyPart part() {
        Map<BlockPos, String> floor = new LinkedHashMap<>(this.canvas.blocks());
        floor.keySet().removeIf(pos -> pos.y() != 0);
        Map<BlockPos, String> rest = new LinkedHashMap<>(this.canvas.blocks());
        rest.keySet().removeAll(floor.keySet());
        return new LobbyPart(floor, rest, List.copyOf(this.texts));
    }
    // endregion

    // region Building
    private void dome() {
        int x = this.directionX * DISTANCE;
        int z = this.directionZ * DISTANCE;
        this.canvas.dome(x, z, RADIUS, FLOOR);
        for (Map.Entry<BlockPos, String> block :
                List.copyOf(this.canvas.blocks().entrySet())) {
            BlockPos pos = block.getKey();
            if (pos.y() < CAP || !StationCanvas.GLASS.equals(block.getValue())) continue;
            this.canvas.set(pos.x(), pos.y(), pos.z(), this.color + "_stained_glass");
        }
        set(0, RADIUS, 0, StationCanvas.LAMP);
        set(0, RADIUS + 1, 0, "end_rod[facing=up]");
    }

    private void keel() {
        for (int layer = 1; layer <= KEEL_LAYERS; layer++) {
            int radius = RADIUS - KEEL_STEP * layer;
            for (int x = -radius; x <= radius; x++) {
                for (int z = -radius; z <= radius; z++) {
                    if (x * x + z * z <= radius * radius) set(x, -layer, z, KEEL);
                }
            }
        }
        set(0, -KEEL_LAYERS - 1, 0, StationCanvas.LAMP);
        set(0, -KEEL_LAYERS - 2, 0, "end_rod[facing=down]");
    }

    /** As far as the outer ring begins; without one it is a balcony. */
    private void way() {
        for (int x = 0; x <= RADIUS + WAY + 2; x++) {
            for (int z = Math.max(0, x - WAY); z <= x + WAY; z++) {
                int farX = DISTANCE + x;
                int farZ = DISTANCE + z;
                boolean isOuterRing = farX * farX + farZ * farZ >= OuterRingBlueprint.INNER * OuterRingBlueprint.INNER;
                if (x * x + z * z <= RADIUS * RADIUS || isOuterRing) continue;
                floor(x, z, x == z ? this.color + "_concrete" : FLOOR);
            }
        }
    }

    /** A colored ring, and lines from both doors to it. */
    private void pattern() {
        for (int x = -RADIUS; x <= RADIUS; x++) {
            for (int z = -RADIUS; z <= RADIUS; z++) {
                int flat = x * x + z * z;
                if (flat > RADIUS * RADIUS) continue;
                boolean isRing = flat > (CIRCLE - 1) * (CIRCLE - 1) && flat <= CIRCLE * CIRCLE;
                boolean isLine = Math.abs(x - z) <= 1 && flat > CIRCLE * CIRCLE;
                if (isRing || isLine) floor(x, z, this.color + "_concrete");
            }
        }
    }

    private void doors() {
        for (int x = -RADIUS; x <= RADIUS; x++) {
            for (int z = -RADIUS; z <= RADIUS; z++) {
                int flat = x * x + z * z;
                // The shell is thicker near the floor
                if (flat > RADIUS * RADIUS || flat <= (RADIUS - 3) * (RADIUS - 3) || x * z <= 0) continue;
                int width = x < 0 ? WIDE_DOOR : NARROW_DOOR;
                int beside = Math.abs(x - z);
                for (int y = 1; y <= DOOR_HEIGHT && beside <= width; y++) set(x, y, z, StationCanvas.AIR);
            }
        }
        frame(-9, -6);
        frame(-6, -9);
        frame(8, 6);
        frame(6, 8);
    }

    private void frame(int x, int z) {
        for (int y = 1; y <= DOOR_HEIGHT; y++) set(x, y, z, PILLAR);
        set(x, DOOR_HEIGHT + 1, z, StationCanvas.LAMP);
    }
    // endregion
}
