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
 * The station on the earth: a square in the open with the portal to the nether in the north, the leader in the west, the shop in
 * the east, a house with beds and one with the storage, and landing pads in the south.
 */
final class EarthBase {

    /** Of the square. */
    private static final int RADIUS = 24;

    private static final int PAD_Z = 32;
    private static final List<Integer> PADS = List.of(0, -16, 16);
    private static final int PORTAL_Z = -13;
    private static final int STAND_X = 10;
    private static final int HOUSE = 12;
    private static final int HOUSE_ROOF = 5;

    /** A pavilion is this wide. */
    private static final int PAVILION = 3;

    private static final String PAVEMENT = "smooth_stone";
    private static final String EDGE = "polished_andesite";

    /** The flat ground. */
    static final Area GROUND = PADS.stream()
            .map(x -> Area.circle(x, PAD_Z, SmallPad.RADIUS + 2))
            .reduce(Area.circle(RADIUS), Area::and)
            .and(Area.rectangle(new BlockPos(-17, 0, RADIUS - 1), new BlockPos(17, 0, RADIUS + 3)));

    private final StationCanvas canvas = new StationCanvas();

    private EarthBase() {}

    static PlanetBase create() {
        EarthBase base = new EarthBase();
        base.ground();
        PortalFrame.addTo(base.canvas, 0, PORTAL_Z);
        base.pavilion(-STAND_X);
        base.pavilion(STAND_X);
        base.bedroom();
        storage().addTo(base.canvas);
        base.lamps();
        PADS.forEach(x -> SmallPad.addTo(base.canvas, x, PAD_Z));
        base.canvas.foundation(Palette.EARTH.ground());
        return new PlanetBase(
                base.canvas.blocks(),
                PADS.stream().map(x -> new BlockPos(x, 1, PAD_Z)).toList(),
                new Spot(new BlockPos(0, 1, 4), 180),
                new Spot(new BlockPos(0, 1, PORTAL_Z + 3), 0),
                new Spot(new BlockPos(-STAND_X, 1, 0), -90),
                new Spot(new BlockPos(STAND_X, 1, -1), 90),
                new Spot(new BlockPos(STAND_X, 1, 1), 90),
                Spot.row(new BlockPos(STAND_X + PAVILION, 1, 0), new BlockPos(0, 0, 1), 90));
    }

    /** In the south-east, its door looks to the west. */
    private static StorageRoom storage() {
        return new StorageRoom(
                new BlockPos(HOUSE, 0, HOUSE), 0, Palette.EARTH, new BlockPos(HOUSE - 1, 1, HOUSE + 3), "north");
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

    /** A round square with a cross of ways, the rest is grass. */
    private static String floor(int x, int z) {
        double distance = Math.hypot(x, z);
        if (distance <= 1) return StationCanvas.LAMP;
        if (distance <= 7) return distance > 6 ? EDGE : PAVEMENT;
        boolean isWay = Math.abs(x) <= 1 && z > PORTAL_Z && z < PAD_Z || Math.abs(z) <= 1 && Math.abs(x) <= STAND_X;
        boolean toHouses = z >= HOUSE - 1 && z <= HOUSE + 1 && Math.abs(x) < HOUSE;
        boolean toPads = Math.abs(z - (PAD_Z - SmallPad.RADIUS - 1)) <= 1 && Math.abs(x) <= 16;
        return isWay || toHouses || toPads ? PAVEMENT : "grass_block[snowy=false]";
    }

    /** Fences with a lantern on top. */
    private void lamps() {
        for (int x : new int[] {-1, 1}) {
            for (int z : new int[] {-1, 1}) {
                lamp(x * 5, z * 5);
                lamp(x * 4, z * PORTAL_Z);
                lamp(x * 13, z * 6);
            }
        }
        lamp(-3, 21);
        lamp(3, 21);
    }

    private void lamp(int x, int z) {
        this.canvas.set(x, 1, z, "spruce_fence");
        this.canvas.set(x, 2, z, "spruce_fence");
        this.canvas.set(x, 3, z, "lantern[hanging=false]");
    }
    // endregion

    // region Houses
    /** A roof on four posts. */
    private void pavilion(int middle) {
        for (int x : new int[] {-PAVILION, PAVILION}) {
            for (int z : new int[] {-PAVILION, PAVILION}) {
                this.canvas.fill(
                        new BlockPos(middle + x, 1, z), new BlockPos(middle + x, 3, z), "stripped_oak_log[axis=y]");
            }
        }
        this.canvas.fill(
                new BlockPos(middle - PAVILION, 0, -PAVILION),
                new BlockPos(middle + PAVILION, 0, PAVILION),
                "spruce_planks");
        this.canvas.fill(
                new BlockPos(middle - PAVILION, 4, -PAVILION),
                new BlockPos(middle + PAVILION, 4, PAVILION),
                "dark_oak_planks");
        this.canvas.set(middle, 4, 0, StationCanvas.LAMP);
    }

    /** In the south-west, its door looks to the east. */
    private void bedroom() {
        this.canvas.room(-HOUSE, HOUSE, StorageRoom.HALF, HOUSE_ROOF, "spruce_planks");
        int wall = -HOUSE + StorageRoom.HALF;
        this.canvas.fill(new BlockPos(wall, 1, HOUSE - 1), new BlockPos(wall, 3, HOUSE + 1), StationCanvas.AIR);
        Furniture room = new Furniture(
                this.canvas, new BlockPos(-HOUSE, 0, HOUSE), Turn.outwards(BlockFace.EAST), Palette.EARTH);
        for (int x : new int[] {-2, 0, 2}) {
            room.bed(x, -3);
            room.bed(x, 3);
        }
        room.set(-3, 1, 0, "crafting_table");
    }
    // endregion
}
