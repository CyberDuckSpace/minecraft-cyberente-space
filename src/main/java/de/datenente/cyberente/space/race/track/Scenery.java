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
package de.datenente.cyberente.space.race.track;

/** Puts something small beside the road. */
@FunctionalInterface
interface Scenery {

    /** Around the place it stands on; x and z from -2 to 2, y = 0 is the first block above the ground. */
    @FunctionalInterface
    interface Canvas {
        void set(int x, int y, int z, String block);
    }

    /** @param kind any number: the same one always gives the same thing */
    void build(int kind, Canvas canvas);

    private static void column(Canvas canvas, int x, int z, int height, String block) {
        for (int y = 0; y < height; y++) canvas.set(x, y, z, block);
    }

    /** Street lamps and towers with lit windows. */
    static void city(int kind, Canvas canvas) {
        if (Math.floorMod(kind, 3) == 0) {
            column(canvas, 0, 0, 5, "polished_deepslate_wall");
            canvas.set(0, 5, 0, "sea_lantern");
            return;
        }
        int height = 5 + Math.floorMod(kind * 7, 6);
        String wall = Math.floorMod(kind, 2) == 0 ? "gray_concrete" : "white_concrete";
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                boolean isCorner = x != 0 && z != 0;
                for (int y = 0; y < height; y++) {
                    boolean isWindow = !isCorner && y % 2 == 1;
                    canvas.set(x, y, z, isWindow ? "light_blue_stained_glass" : wall);
                }
                canvas.set(x, height, z, x == 0 && z == 0 ? "sea_lantern" : wall);
            }
        }
    }

    /** Rocks, pillars and dead trunks. */
    static void desert(int kind, Canvas canvas) {
        switch (Math.floorMod(kind, 3)) {
            case 0 -> {
                column(canvas, 0, 0, 4, "cut_sandstone");
                canvas.set(0, 4, 0, "chiseled_sandstone");
                canvas.set(0, 5, 0, "lantern[hanging=false]");
            }
            case 1 -> {
                column(canvas, 0, 0, 3, "red_sandstone");
                column(canvas, 1, 0, 2, "red_sandstone");
                column(canvas, 0, 1, 1, "red_sandstone");
                column(canvas, -1, 0, 1, "sandstone");
            }
            default -> {
                column(canvas, 0, 0, 4, "stripped_acacia_log[axis=y]");
                canvas.set(1, 2, 0, "stripped_acacia_log[axis=x]");
                canvas.set(-1, 3, 0, "stripped_acacia_log[axis=x]");
            }
        }
    }

    /** Boulders and beacons. */
    static void moon(int kind, Canvas canvas) {
        if (Math.floorMod(kind, 2) == 0) {
            column(canvas, 0, 0, 3, "end_stone_brick_wall");
            canvas.set(0, 3, 0, "sea_lantern");
            canvas.set(0, 4, 0, "end_rod[facing=up]");
            return;
        }
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                int height = 3 - Math.abs(x) - Math.abs(z);
                column(canvas, x, z, height, Math.floorMod(kind, 4) == 1 ? "end_stone" : "tuff");
            }
        }
    }

    /** Spruces and lanterns. */
    static void forest(int kind, Canvas canvas) {
        if (Math.floorMod(kind, 4) == 0) {
            column(canvas, 0, 0, 3, "spruce_fence");
            canvas.set(0, 3, 0, "lantern[hanging=false]");
            return;
        }
        int trunk = 4 + Math.floorMod(kind * 5, 3);
        String leaves = "spruce_leaves[persistent=true]";
        for (int y = 2; y <= trunk; y++) {
            int reach = (trunk - y) % 2 == 0 ? 1 : 2;
            for (int x = -reach; x <= reach; x++) {
                for (int z = -reach; z <= reach; z++) {
                    if (Math.abs(x) + Math.abs(z) <= reach) canvas.set(x, y, z, leaves);
                }
            }
        }
        column(canvas, 0, 0, trunk, "spruce_log[axis=y]");
        canvas.set(0, trunk + 1, 0, leaves);
    }
}
