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

import org.bukkit.block.BlockFace;

/** The wall of the {@link MarsFortress} with its towers and gates, and the fence in front of it. */
final class FortressWall {

    private static final int WEST = -MarsFortress.HALF_WIDTH;
    private static final int EAST = MarsFortress.HALF_WIDTH;
    private static final int NORTH = MarsFortress.NORTH;
    private static final int SOUTH = MarsFortress.SOUTH;

    /** Where players walk on the wall. */
    private static final int TOP = 5;

    private static final int PILLARS = 6;
    private static final int GATE_HALF = 2;
    private static final int TOWER_TOP = 9;

    /** So far the landing pad reaches beside the door: there is no fence. */
    private static final int PAD = 11;

    private static final String STONE = "red_terracotta";
    private static final String DARK = "red_nether_bricks";
    private static final String WALK = "polished_granite";
    private static final String FENCE = "nether_brick_fence";
    private static final String GATE = "crimson_fence_gate[facing=north,in_wall=false,open=false,powered=false]";
    private static final String LIGHT = "shroomlight";

    private final StationCanvas canvas;
    private final StationSketch sketch;

    FortressWall(StationSketch sketch) {
        this.sketch = sketch;
        this.canvas = sketch.canvas;
    }

    void draw() {
        for (int x = WEST; x <= EAST; x++) {
            if (Math.abs(x) > GATE_HALF) column(x, NORTH, x, NORTH + 1);
            column(x, SOUTH, x, SOUTH - 1);
        }
        for (int z = NORTH; z <= SOUTH; z++) {
            column(WEST, z, WEST + 1, z);
            column(EAST, z, EAST - 1, z);
        }
        entrance();
        for (int x : new int[] {-MarsFortress.GATE_X, MarsFortress.GATE_X}) gate(x, NORTH, BlockFace.NORTH);
        gate(0, SOUTH, BlockFace.SOUTH);
        for (int x : new int[] {WEST + 1, EAST - 1}) {
            tower(x, NORTH + 1, 2);
            tower(x, SOUTH - 1, 2);
            tower(x, (NORTH + SOUTH) / 2, 1);
        }
        for (int x : new int[] {-48, 48}) {
            tower(x, NORTH, 1);
            tower(x, SOUTH, 1);
        }
        fence();
    }

    // region Wall
    /** One block of the outer side with the one behind it. */
    private void column(int x, int z, int innerX, int innerZ) {
        int along = x == WEST || x == EAST ? z : x;
        boolean isPillar = Math.floorMod(along, PILLARS) == 0;
        this.canvas.fill(new BlockPos(x, 0, z), new BlockPos(x, 1, z), DARK);
        this.canvas.fill(new BlockPos(x, 2, z), new BlockPos(x, TOP - 1, z), isPillar ? DARK : STONE);
        this.canvas.set(x, TOP, z, DARK);
        boolean isMerlon = Math.floorMod(along, 3) == 0;
        this.canvas.set(x, TOP + 1, z, isMerlon ? DARK : FENCE);
        if (isPillar) this.canvas.set(x, TOP + 2, z, FENCE);

        boolean isRoom = StorageRoom.MARS.contains(new BlockPos(innerX, 1, innerZ));
        if (!isRoom) this.canvas.fill(new BlockPos(innerX, 0, innerZ), new BlockPos(innerX, TOP - 1, innerZ), STONE);
        this.canvas.set(innerX, TOP, innerZ, Math.floorMod(along, 8) == 4 ? LIGHT : WALK);
    }

    private void tower(int x, int z, int half) {
        this.canvas.fill(new BlockPos(x - half, 0, z - half), new BlockPos(x + half, TOWER_TOP - 1, z + half), STONE);
        for (int dx : new int[] {-half, half}) {
            for (int dz : new int[] {-half, half}) {
                this.canvas.fill(new BlockPos(x + dx, 0, z + dz), new BlockPos(x + dx, TOWER_TOP, z + dz), DARK);
                this.canvas.set(x + dx, TOWER_TOP + 1, z + dz, FENCE);
            }
        }
        this.canvas.fill(
                new BlockPos(x - half, TOWER_TOP - 1, z - half), new BlockPos(x + half, TOWER_TOP - 1, z + half), DARK);
        for (int along = 1 - half; along < half; along++) {
            for (int side : new int[] {-half, half}) {
                this.canvas.set(x + along, TOWER_TOP, z + side, FENCE);
                this.canvas.set(x + side, TOWER_TOP, z + along, FENCE);
            }
        }
        this.canvas.set(x, TOWER_TOP, z, LIGHT);
    }
    // endregion

    // region Gates
    /** Over the door of the dome, where everybody comes in. */
    private void entrance() {
        for (int x : new int[] {-4, 4}) {
            tower(x, NORTH, 1);
            this.canvas.set(x, TOWER_TOP - 3, NORTH - 2, "orange_wall_banner[facing=north]");
        }
        this.canvas.fill(new BlockPos(-GATE_HALF, TOP, NORTH), new BlockPos(GATE_HALF, TOP + 1, NORTH), DARK);
        this.canvas.fill(new BlockPos(-GATE_HALF, TOP, NORTH + 1), new BlockPos(GATE_HALF, TOP, NORTH + 1), WALK);
        this.canvas.fill(new BlockPos(-GATE_HALF, TOP + 2, NORTH), new BlockPos(GATE_HALF, TOP + 2, NORTH), FENCE);
    }

    /** Wide enough for a car; the fence gates in it keep monsters out. */
    private void gate(int x, int z, BlockFace outwards) {
        int inwards = -outwards.getModZ();
        int from = Math.min(z, z + inwards);
        int to = Math.max(z, z + inwards);
        this.canvas.fill(new BlockPos(x - GATE_HALF, 0, from), new BlockPos(x + GATE_HALF, 0, to), WALK);
        this.canvas.fill(
                new BlockPos(x - GATE_HALF, 1, from), new BlockPos(x + GATE_HALF, TOP - 1, to), StationCanvas.AIR);
        this.canvas.fill(new BlockPos(x - GATE_HALF, 1, z), new BlockPos(x + GATE_HALF, 1, z), GATE);
        this.canvas.fill(new BlockPos(x - GATE_HALF, TOP - 1, z), new BlockPos(x + GATE_HALF, TOP - 1, z), "iron_bars");
        this.canvas.set(x, 0, z, StationCanvas.LAMP);
        for (int side : new int[] {-1, 1}) {
            int tower = x + side * (GATE_HALF + 2);
            tower(tower, z, 1);
            this.canvas.set(
                    tower,
                    TOWER_TOP - 3,
                    z + 2 * outwards.getModZ(),
                    "orange_wall_banner[facing=" + StationSketch.name(outwards) + "]");
            ladder(x + side * (GATE_HALF + 4), z + 2 * inwards, outwards.getOppositeFace());
        }
        this.sketch.sign(new BlockPos(x, TOP, z + outwards.getModZ()), outwards, "station.sign.fortress");
    }

    /** From the yard up to the walk. */
    private void ladder(int x, int z, BlockFace facing) {
        this.canvas.fill(
                new BlockPos(x, 1, z),
                new BlockPos(x, TOP, z),
                "ladder[facing=" + StationSketch.name(facing) + ",waterlogged=false]");
    }
    // endregion

    // region Fence
    private void fence() {
        int distance = MarsFortress.FENCE_DISTANCE;
        for (int x = WEST - distance; x <= EAST + distance; x++) {
            boolean isGate = Math.abs(Math.abs(x) - MarsFortress.GATE_X) <= GATE_HALF;
            if (Math.abs(x) > PAD) post(x, NORTH - distance, isGate);
            post(x, SOUTH + distance, Math.abs(x) <= GATE_HALF);
        }
        for (int z = NORTH - distance; z <= SOUTH + distance; z++) {
            post(WEST - distance, z, false);
            post(EAST + distance, z, false);
        }
    }

    private void post(int x, int z, boolean isGate) {
        if (isGate) {
            this.canvas.set(x, 0, z, WALK);
            this.canvas.set(x, 1, z, GATE);
            return;
        }
        this.canvas.set(x, 0, z, DARK);
        this.canvas.set(x, 1, z, FENCE);
        boolean isHigh = Math.floorMod(x + z, 8) == 0;
        this.canvas.set(x, 2, z, isHigh ? LIGHT : FENCE);
    }
    // endregion
}
