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

import de.datenente.cyberente.space.bases.SmallPad;
import de.datenente.cyberente.space.moon.station.Area;
import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.moon.station.Furniture;
import de.datenente.cyberente.space.moon.station.Palette;
import de.datenente.cyberente.space.moon.station.StationCanvas;
import de.datenente.cyberente.space.moon.station.StorageRoom;
import de.datenente.cyberente.space.moon.station.Turn;
import de.datenente.cyberente.space.planets.PlanetBase.Spot;
import java.util.List;
import org.bukkit.block.BlockFace;

/**
 * The station on Verdania, a refuge for animals: a dome with the leader and the shop, a run for the rescued ones in the north,
 * a house with beds and one with the storage, and landing pads in the south.
 */
final class VerdaniaBase {

    /** Of the clearing. */
    private static final int RADIUS = 27;

    private static final int PAD_Z = 35;

    /** Reaches from the arrival over all of it. */
    static final int STATION_RADIUS = 46;

    private static final List<Integer> PADS = List.of(0, -16, 16);
    private static final int DOME = 10;
    private static final int STAND_X = 6;
    private static final int HOUSE_X = 17;
    private static final int HOUSE_Z = 9;
    private static final int HOUSE_ROOF = 5;
    private static final int RUN_Z = -19;
    private static final int RUN = 6;

    private static final String WAY = "moss_block";
    private static final String EDGE = "stripped_warped_stem[axis=y]";
    private static final String GRASS = "grass_block[snowy=false]";
    private static final String GLOW = "shroomlight";

    /** The flat ground. */
    static final Area GROUND = PADS.stream()
            .map(x -> Area.circle(x, PAD_Z, SmallPad.RADIUS + 2))
            .reduce(Area.circle(RADIUS), Area::and)
            .and(Area.rectangle(new BlockPos(-17, 0, RADIUS - 5), new BlockPos(17, 0, RADIUS + 3)));

    private final StationCanvas canvas = new StationCanvas();

    private VerdaniaBase() {}

    static PlanetBase create() {
        VerdaniaBase base = new VerdaniaBase();
        base.ground();
        base.dome();
        base.run();
        base.bedroom();
        storage().addTo(base.canvas);
        base.lamps();
        PADS.forEach(x -> SmallPad.addTo(base.canvas, x, PAD_Z));
        base.canvas.foundation(Palette.VERDANIA.ground());
        return new PlanetBase(
                base.canvas.blocks(),
                PADS.stream().map(x -> new BlockPos(x, 1, PAD_Z)).toList(),
                new Spot(new BlockPos(0, 1, 4), 180),
                null,
                new Spot(new BlockPos(-STAND_X, 1, 0), -90),
                new Spot(new BlockPos(STAND_X, 1, -1), 90),
                new Spot(new BlockPos(STAND_X, 1, 1), 90),
                // Beside the ender chest, on the other side of the way
                Spot.row(new BlockPos(4, 1, 3 - DOME), new BlockPos(1, 0, 0), 0));
    }

    /** In the south-east, its door looks to the west. */
    private static StorageRoom storage() {
        return new StorageRoom(
                new BlockPos(HOUSE_X, 0, HOUSE_Z), 0, Palette.VERDANIA, new BlockPos(-3, 1, -6), "south");
    }

    // region Ground
    private void ground() {
        int reach = GROUND.reach();
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                if (GROUND.distance(x, z) <= 0) this.canvas.set(x, 0, z, floor(x, z));
            }
        }
    }

    /** Mossy ways with a glowing edge, the rest is grass. */
    private static String floor(int x, int z) {
        int south = PAD_Z - SmallPad.RADIUS;
        boolean isMain = Math.abs(x) <= 1 && z > RUN_Z && z < south;
        boolean toHouses = Math.abs(z - HOUSE_Z) <= 1 && Math.abs(x) < HOUSE_X;
        boolean toPads = Math.abs(z - (south - 1)) <= 1 && Math.abs(x) <= 16;
        if (isMain || toHouses || toPads) return WAY;
        boolean isEdge = Math.abs(x) == 2 && z > DOME && z < south - 2 && z != HOUSE_Z;
        return isEdge && z % 4 == 0 ? GLOW : GRASS;
    }

    /** Stems with a light on top, like small mushrooms. */
    private void lamps() {
        for (int side : new int[] {-1, 1}) {
            lamp(side * 5, 15);
            lamp(side * 5, 23);
            lamp(side * 13, 0);
            lamp(side * 13, 20);
            lamp(side * 11, -14);
            lamp(side * 21, -4);
        }
    }

    private void lamp(int x, int z) {
        this.canvas.fill(new BlockPos(x, 1, z), new BlockPos(x, 3, z), "warped_stem[axis=y]");
        this.canvas.fill(new BlockPos(x - 1, 4, z - 1), new BlockPos(x + 1, 4, z + 1), "warped_wart_block");
        this.canvas.set(x, 4, z, GLOW);
    }
    // endregion

    // region Buildings
    /** Open to the south and the north. */
    private void dome() {
        this.canvas.dome(0, 0, DOME, "smooth_quartz");
        for (int side : new int[] {-1, 1}) {
            int from = side > 0 ? DOME - 2 : -DOME;
            this.canvas.fill(new BlockPos(-2, 1, from), new BlockPos(2, 4, from + 2), EDGE);
            this.canvas.fill(new BlockPos(-1, 1, from), new BlockPos(1, 3, from + 2), StationCanvas.AIR);
        }
        for (int x : new int[] {-STAND_X, STAND_X}) {
            for (int z : new int[] {-3, 3}) {
                this.canvas.set(x, 1, z, "moss_block");
                this.canvas.set(x, 2, z, "torchflower");
            }
        }
    }

    /** A run with a roof for bad weather and an open gate. */
    private void run() {
        for (int x = -RUN; x <= RUN; x++) {
            for (int z = -RUN; z <= RUN; z++) {
                boolean isFence = Math.abs(x) == RUN || Math.abs(z) == RUN;
                boolean isGate = z == RUN && Math.abs(x) <= 1;
                this.canvas.set(x, 0, RUN_Z + z, isFence ? EDGE : WAY);
                if (isFence && !isGate) this.canvas.set(x, 1, RUN_Z + z, fence(x, z));
            }
        }
        for (int x : new int[] {-4, 4}) {
            this.canvas.fill(
                    new BlockPos(x, 1, RUN_Z - 4), new BlockPos(x, 3, RUN_Z - 4), "stripped_warped_stem[axis=y]");
        }
        this.canvas.fill(new BlockPos(-5, 4, RUN_Z - 5), new BlockPos(5, 4, RUN_Z - 2), "warped_planks");
        this.canvas.set(0, 4, RUN_Z - 3, GLOW);
        this.canvas.set(3, 1, RUN_Z - 4, "hay_block[axis=y]");
        this.canvas.set(-3, 1, RUN_Z - 4, "composter[level=0]");
    }

    /** It holds on to its neighbours, but not across the gate. */
    private static String fence(int x, int z) {
        boolean alongX = Math.abs(z) == RUN;
        boolean alongZ = Math.abs(x) == RUN;
        boolean east = alongX && x < RUN && !(z == RUN && x == -2);
        boolean west = alongX && x > -RUN && !(z == RUN && x == 2);
        boolean south = alongZ && z < RUN;
        boolean north = alongZ && z > -RUN;
        return "warped_fence[east=" + east + ",north=" + north + ",south=" + south + ",waterlogged=false,west=" + west
                + "]";
    }

    /** In the south-west, its door looks to the east. */
    private void bedroom() {
        this.canvas.room(-HOUSE_X, HOUSE_Z, StorageRoom.HALF, HOUSE_ROOF, "warped_planks");
        int wall = -HOUSE_X + StorageRoom.HALF;
        this.canvas.fill(new BlockPos(wall, 1, HOUSE_Z - 1), new BlockPos(wall, 3, HOUSE_Z + 1), StationCanvas.AIR);
        Furniture room = new Furniture(
                this.canvas, new BlockPos(-HOUSE_X, 0, HOUSE_Z), Turn.outwards(BlockFace.EAST), Palette.VERDANIA);
        for (int x : new int[] {-2, 0, 2}) {
            room.bed(x, -3);
            room.bed(x, 3);
        }
        room.set(-3, 1, 0, "crafting_table");
    }
    // endregion
}
