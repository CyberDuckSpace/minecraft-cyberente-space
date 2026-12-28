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

import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import org.bukkit.block.BlockFace;

/**
 * The tunnel from a module of the moon station to the landing pad, relative to the hub center and the floor of the station. A
 * door at each end keeps the air in. Stairs lead to the pad if it lies higher or lower.
 *
 * <p>Pure data without a world, so the layout can be tested.
 */
final class TunnelBlueprint {

    private static final String FLOOR = "smooth_quartz";
    private static final int HEADROOM = 3;

    /** Whoever climbs a step still has their head over the one before. */
    private static final int MORE_OVER_STAIRS = 1;

    /** Level ground at both ends, with the doors. */
    private static final int LEVEL = 3;

    /** Where it stands now; up to 0.2.7 it was in the way of the tunnel to the east. */
    static final BlockPos STONECUTTER = new BlockPos(38, 1, 3);

    private final StationCanvas canvas = new StationCanvas();
    private final BlockFace direction;
    private final int start;
    private final int end;

    /** How much higher the pad is. */
    private final int rise;

    /** Additional headroom over stairs. */
    private final int moreOverStairs;

    private TunnelBlueprint(BlockFace direction, int start, int end, int rise, int moreOverStairs) {
        this.direction = direction;
        this.start = start;
        this.end = end;
        this.rise = rise;
        this.moreOverStairs = moreOverStairs;
    }

    /**
     * All blocks of the tunnel.
     *
     * @param x of the pad, relative to the hub center
     * @param z the same; the pad lies straight in one direction
     * @param rise how much higher the floor of the pad is
     * @return empty if the pad lies elsewhere or too high or low for stairs
     */
    static Optional<Map<BlockPos, String>> create(int x, int z, int rise) {
        return create(x, z, rise, MORE_OVER_STAIRS);
    }

    /** How it was built up to 0.2.8: nobody could walk up the stairs without bumping their head. */
    static Optional<Map<BlockPos, String>> createWithLowRoof(int x, int z, int rise) {
        return create(x, z, rise, 0);
    }

    private static Optional<Map<BlockPos, String>> create(int x, int z, int rise, int moreOverStairs) {
        if ((x == 0) == (z == 0)) return Optional.empty();
        BlockFace direction = direction(x, z);
        int start = moduleEnd(direction);
        int end = Math.abs(x + z) - PadBlueprint.PAD_RADIUS - 1;
        if (end - start - 2 * LEVEL < Math.abs(rise)) return Optional.empty();
        TunnelBlueprint tunnel = new TunnelBlueprint(direction, start, end, rise, moreOverStairs);
        tunnel.build();
        return Optional.of(tunnel.canvas.blocks());
    }

    /** The way from the station to a pad straight in one direction. */
    static BlockFace direction(int x, int z) {
        return x > 0 ? BlockFace.EAST : x < 0 ? BlockFace.WEST : z > 0 ? BlockFace.SOUTH : BlockFace.NORTH;
    }

    /** Where the door to the station is: in the wall of the room or dome, in the south at the end of the drive. */
    static int moduleEnd(BlockFace direction) {
        return switch (direction) {
            case NORTH -> StationBlueprint.GREENHOUSE_DISTANCE + StationBlueprint.GREENHOUSE_RADIUS;
            case SOUTH -> StationBlueprint.ROOM_DISTANCE + StationBlueprint.ROOM_HALF + 4;
            default -> StationBlueprint.ROOM_DISTANCE + StationBlueprint.ROOM_HALF;
        };
    }

    private int floor(int distance) {
        int climbed = Math.clamp(distance - this.start - LEVEL + 1, 0, Math.abs(this.rise));
        return Integer.signum(this.rise) * climbed;
    }

    /** The stairs stand on the lower one of two blocks of the way. */
    private boolean hasStairs(int distance) {
        return floor(distance + 1) > floor(distance) || floor(distance - 1) > floor(distance);
    }

    private void build() {
        // The shell of the greenhouse is thicker near the floor
        int first = this.direction == BlockFace.NORTH ? this.start - 1 : this.start;
        for (int distance = first; distance <= this.end; distance++) section(distance);
        for (int distance = this.start; distance < this.end; distance++) stairs(distance);
        open(first - 1);
        open(this.end + 1);
        if (this.direction == BlockFace.EAST) {
            this.canvas.set(STONECUTTER.x(), STONECUTTER.y(), STONECUTTER.z(), StationBlueprint.STONECUTTER);
        }
        door(this.start);
        door(this.end);
        // The rim of the pad is round: level ground on both sides of its tip
        set(this.end + 1, -1, this.rise, FLOOR);
        set(this.end + 1, 1, this.rise, FLOOR);
    }

    /** One block of the way with floor, walls and roof. */
    private void section(int distance) {
        int floor = floor(distance);
        int headroom = hasStairs(distance) ? HEADROOM + this.moreOverStairs : HEADROOM;
        int half = StationCanvas.CORRIDOR_HALF_WIDTH;
        boolean lamp = Math.floorMod(distance, StationCanvas.LAMP_SPACING) == 0;
        for (int side = -half; side <= half; side++) {
            boolean wall = Math.abs(side) == half;
            set(distance, side, floor, lamp && side == 0 ? StationCanvas.LAMP : FLOOR);
            for (int y = 1; y <= headroom; y++) {
                boolean window = wall && y == 2 && !lamp;
                set(
                        distance,
                        side,
                        floor + y,
                        window ? StationCanvas.GLASS : wall ? StationCanvas.WALL : StationCanvas.AIR);
            }
            set(distance, side, floor + headroom + 1, wall ? StationCanvas.WALL : StationCanvas.GLASS);
        }
    }

    /** Between this block of the way and the next. */
    private void stairs(int distance) {
        int step = floor(distance + 1) - floor(distance);
        if (step == 0) return;
        int low = step > 0 ? distance : distance + 1;
        BlockFace up = step > 0 ? this.direction : this.direction.getOppositeFace();
        for (int side = -1; side <= 1; side++) {
            set(
                    low,
                    side,
                    floor(low) + 1,
                    "smooth_quartz_stairs[facing=" + name(up) + ",half=bottom,shape=straight,waterlogged=false]");
        }
    }

    /** Room to walk in front of a door. */
    private void open(int distance) {
        int floor = distance > this.end ? this.rise : 0;
        for (int side = -1; side <= 1; side++) {
            for (int y = 1; y <= HEADROOM; y++) set(distance, side, floor + y, StationCanvas.AIR);
        }
    }

    /** An iron door with a button on both sides, against monsters. */
    private void door(int distance) {
        int floor = floor(distance);
        for (int side = -1; side <= 1; side++) {
            for (int y = 1; y <= HEADROOM; y++) set(distance, side, floor + y, StationCanvas.WALL);
        }
        String door = "iron_door[facing=" + name(this.direction) + ",half=%s,hinge=left,open=false,powered=false]";
        set(distance, 0, floor + 1, door.formatted("lower"));
        set(distance, 0, floor + 2, door.formatted("upper"));
        String button = "stone_button[face=wall,facing=%s,powered=false]";
        set(distance - 1, 1, floor + 2, button.formatted(name(this.direction.getOppositeFace())));
        set(distance + 1, 1, floor + 2, button.formatted(name(this.direction)));
    }

    private static String name(BlockFace face) {
        return face.name().toLowerCase(Locale.ROOT);
    }

    private void set(int distance, int side, int y, String block) {
        int x = this.direction.getModX() * distance + Math.abs(this.direction.getModZ()) * side;
        int z = this.direction.getModZ() * distance + Math.abs(this.direction.getModX()) * side;
        this.canvas.set(x, y, z, block);
    }
}
