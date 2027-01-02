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

/**
 * The tower of the moon station with its defense laser on top. Nobody has to climb it: the console at its foot shows what
 * a click on the laser would.
 */
final class LaserTower {

    /** Close enough to the hub that the laser reaches the far ends of the station, see {@code MoonLasers.RANGE}. */
    private static final int X = 17;

    private static final int Z = 17;

    private static final int BASE_TOP = 3;
    private static final int PLATFORM = 12;

    /** Half the width of base and platform. */
    private static final int WIDE = 2;

    /** Above its 3x3 metal blocks, with nothing but the sky over it. */
    static final BlockPos LASER = new BlockPos(X, PLATFORM + 2, Z);

    /** In the southern side of the base, where the ways from garage and landing pad meet. */
    static final BlockPos CONSOLE = new BlockPos(X, 2, Z + WIDE);

    static final BlockPos SIGN = new BlockPos(X, BASE_TOP, Z + WIDE + 1);

    private static final String DARK = "gray_concrete";
    private static final String LIGHT = "light_gray_concrete";
    private static final String WARNING = "red_concrete";
    private static final String METAL = "iron_block";

    /**
     * What is made to work once it is built.
     *
     * @param laser on top
     * @param sign above the console
     */
    record Place(BlockPos laser, BlockPos console, BlockPos sign) {

        Place plus(BlockPos way) {
            return new Place(this.laser.plus(way), this.console.plus(way), this.sign.plus(way));
        }
    }

    static final Place PLACE = new Place(LASER, CONSOLE, SIGN);

    private final StationCanvas canvas;

    private LaserTower(StationCanvas canvas) {
        this.canvas = canvas;
    }

    /** The blocks only; {@link MoonStation} makes laser and console work. */
    static void addTo(StationCanvas canvas) {
        LaserTower tower = new LaserTower(canvas);
        tower.base();
        tower.shaft();
        tower.platform();
    }

    private void fill(int half, int from, int to, String block) {
        this.canvas.fill(new BlockPos(X - half, from, Z - half), new BlockPos(X + half, to, Z + half), block);
    }

    private void corners(int half, int from, int to, String block) {
        for (int dx : new int[] {-half, half}) {
            for (int dz : new int[] {-half, half}) {
                this.canvas.fill(new BlockPos(X + dx, from, Z + dz), new BlockPos(X + dx, to, Z + dz), block);
            }
        }
    }

    /** The middle block of all four sides. */
    private void sides(int half, int y, String block) {
        this.canvas.set(X - half, y, Z, block);
        this.canvas.set(X + half, y, Z, block);
        this.canvas.set(X, y, Z - half, block);
        this.canvas.set(X, y, Z + half, block);
    }

    private void base() {
        fill(WIDE, 0, BASE_TOP, DARK);
        corners(WIDE, BASE_TOP, BASE_TOP, StationCanvas.LAMP);
        this.canvas.set(
                CONSOLE.x(), CONSOLE.y(), CONSOLE.z(), "crafter[crafting=false,orientation=south_up,triggered=false]");
        this.canvas.set(SIGN.x(), SIGN.y(), SIGN.z(), "birch_wall_sign[facing=south,waterlogged=false]");
    }

    private void shaft() {
        int top = PLATFORM - 1;
        fill(1, BASE_TOP + 1, top, LIGHT);
        corners(1, BASE_TOP + 1, top, "quartz_pillar[axis=y]");
        sides(1, BASE_TOP + 2, StationCanvas.LAMP);
        sides(1, BASE_TOP + 4, WARNING);
        sides(1, top - 1, StationCanvas.LAMP);
        // They seem to carry the platform
        for (int along = -1; along <= 1; along++) {
            this.canvas.set(X - WIDE, top, Z + along, strut("east"));
            this.canvas.set(X + WIDE, top, Z + along, strut("west"));
            this.canvas.set(X + along, top, Z - WIDE, strut("south"));
            this.canvas.set(X + along, top, Z + WIDE, strut("north"));
        }
    }

    private static String strut(String facing) {
        return "quartz_stairs[facing=" + facing + ",half=top,shape=straight,waterlogged=false]";
    }

    /** No wider than it must be: the beam goes past its edge to what is below. */
    private void platform() {
        fill(WIDE, PLATFORM, PLATFORM, DARK);
        corners(WIDE, PLATFORM, PLATFORM, WARNING);
        corners(WIDE, PLATFORM + 1, PLATFORM + 1, "redstone_torch[lit=true]");
        fill(1, PLATFORM + 1, PLATFORM + 1, METAL);
        this.canvas.set(LASER.x(), LASER.y(), LASER.z(), "blast_furnace[facing=south,lit=false]");
    }
}
