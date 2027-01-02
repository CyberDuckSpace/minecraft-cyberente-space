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
import java.util.Map;
import java.util.stream.Stream;

/**
 * The landing pads for UFOs, bright enough to be seen from high above: a round pad with a runway across it, or, on
 * Mars, a small station with such a pad in front. Relative to the center and the floor.
 */
final class PadBlueprint {

    static final int PAD_RADIUS = 20;

    /** Places for UFOs on the pad, the best first; far enough from each other and from the masts. */
    private static final List<BlockPos> PARKING = List.of(
            new BlockPos(0, 1, 0),
            new BlockPos(12, 1, 0),
            new BlockPos(-12, 1, 0),
            new BlockPos(0, 1, 12),
            new BlockPos(0, 1, -12));

    /** Where players arrive without a UFO: beside the target, between the parking places. */
    static final BlockPos PAD_ARRIVAL = new BlockPos(8, 1, 8);

    static final float PAD_ARRIVAL_YAW = 135f;

    /** Everything of the small station fits into this distance from its center. */
    static final int STATION_RADIUS = 31;

    /** The pad of the small station lies north of its center, the dome south. */
    static final int STATION_PAD_Z = -10;

    static final int DOME_Z = 21;
    static final int DOME_RADIUS = 9;

    /** Where players of the small station appear: in the dome. */
    static final BlockPos STATION_SPAWN = new BlockPos(0, 1, DOME_Z);

    /** The mission leader stands at the far side of the dome and looks at its middle. */
    static final BlockPos STATION_LEADER = new BlockPos(4, 1, DOME_Z + 4);

    static final float STATION_LEADER_YAW = 135f;

    /** The shopkeeper stands across from the leader, beside the door. */
    static final BlockPos STATION_SHOP = new BlockPos(-4, 1, DOME_Z - 4);

    static final float STATION_SHOP_YAW = -45f;

    /** Who buys from players stands next to her, in front of the beds. */
    static final BlockPos STATION_BUYER = new BlockPos(-4, 1, DOME_Z - 2);

    static final float STATION_BUYER_YAW = -63f;

    private static final String GROUND = "gray_concrete";
    private static final String RUNWAY = "black_concrete";
    private static final String MARK = "white_concrete";
    private static final String TARGET = "yellow_concrete";
    private static final int RUNWAY_HALF_WIDTH = 5;
    private static final int CIRCLE_RADIUS = 8;
    private static final int MAST_OFFSET = 13;
    private static final int MAST_HEIGHT = 5;

    private final StationCanvas canvas = new StationCanvas();

    /**
     * What is built and what is known about it.
     *
     * @param landing where UFOs come down, the best first
     */
    record Building(Map<BlockPos, String> blocks, List<BlockPos> landing) {}

    private PadBlueprint() {}

    /** Where UFOs come down on the pad of the moon or of a station on Mars, the best first. */
    static List<BlockPos> landing(boolean isMars) {
        int north = isMars ? STATION_PAD_Z : 0;
        return PARKING.stream()
                .map(place -> place.plus(new BlockPos(0, 0, north)))
                .toList();
    }

    /** Only the pad. */
    static Building pad() {
        PadBlueprint pad = new PadBlueprint();
        pad.pad(0);
        pad.canvas.foundation();
        return new Building(pad.canvas.blocks(), landing(false));
    }

    /** The pad with a small dome beside it. */
    static Building station() {
        return station(true);
    }

    /** @param hasStorageRoom false for a station from before there was one */
    static Building station(boolean hasStorageRoom) {
        PadBlueprint station = new PadBlueprint();
        station.pad(STATION_PAD_Z);
        station.dome();
        // It moves out of the way to the room
        station.canvas.set(6, 1, DOME_Z - (hasStorageRoom ? 1 : 2), "crafting_table");
        if (hasStorageRoom) StorageRoom.MARS.addTo(station.canvas);
        else StorageCorner.MARS.addTo(station.canvas);
        station.canvas.foundation(Palette.MARS.ground());
        return new Building(station.canvas.blocks(), landing(true));
    }

    // region Pad
    private void pad(int centerZ) {
        for (int x = -PAD_RADIUS; x <= PAD_RADIUS; x++) {
            for (int z = -PAD_RADIUS; z <= PAD_RADIUS; z++) {
                if (x * x + z * z <= PAD_RADIUS * PAD_RADIUS) this.canvas.set(x, 0, centerZ + z, paint(x, z));
            }
        }
        for (int x : new int[] {-MAST_OFFSET, MAST_OFFSET}) {
            for (int z : new int[] {-MAST_OFFSET, MAST_OFFSET}) mast(x, centerZ + z);
        }
    }

    /** The floor of the pad at this place. */
    static String paint(int x, int z) {
        double distance = Math.sqrt(x * x + z * z);
        if (distance > PAD_RADIUS - 1.5) return rim(x, z);
        if (distance <= CIRCLE_RADIUS) return circle(x, z, distance);
        if (Math.abs(z) > RUNWAY_HALF_WIDTH) return light(x, z) ? StationCanvas.LAMP : GROUND;
        return runway(x, z);
    }

    /** Lamps between yellow and black stripes. */
    private static String rim(int x, int z) {
        long part = Math.floorMod(Math.round(Math.toDegrees(Math.atan2(z, x)) / 7.5), 4L);
        return part == 0 ? StationCanvas.LAMP : part == 2 ? RUNWAY : TARGET;
    }

    /** The target in the middle: a cross in two rings. */
    private static String circle(int x, int z, double distance) {
        if (x == 0 && z == 0) return StationCanvas.LAMP;
        if (distance > CIRCLE_RADIUS - 1) return x == 0 || z == 0 ? StationCanvas.LAMP : MARK;
        if (distance > 3.5 && distance <= 4.5) return x == 0 || z == 0 ? StationCanvas.LAMP : TARGET;
        return distance <= 3.5 && (x == 0 || z == 0) ? TARGET : GROUND;
    }

    private static String runway(int x, int z) {
        int along = Math.abs(x);
        if (Math.abs(z) == RUNWAY_HALF_WIDTH) return Math.floorMod(along, 3) == 0 ? StationCanvas.LAMP : MARK;
        // The stripes at both ends, then a dashed line
        if (along >= 15 && along <= 17) return Math.floorMod(z, 2) == 0 ? RUNWAY : MARK;
        return z == 0 && along % 4 < 2 ? MARK : RUNWAY;
    }

    private static boolean light(int x, int z) {
        return Math.floorMod(x, 5) == 0 && Math.floorMod(z, 5) == 0;
    }

    private void mast(int x, int z) {
        this.canvas.set(x, 0, z, "iron_block");
        this.canvas.fill(new BlockPos(x, 1, z), new BlockPos(x, MAST_HEIGHT - 1, z), "quartz_pillar[axis=y]");
        this.canvas.set(x, MAST_HEIGHT, z, StationCanvas.LAMP);
        this.canvas.set(x, MAST_HEIGHT + 1, z, "end_rod[facing=up]");
    }
    // endregion

    // region Dome
    private void dome() {
        this.canvas.dome(0, DOME_Z, DOME_RADIUS, "smooth_quartz");
        int door = DOME_Z - DOME_RADIUS;
        // A short tunnel through the shell, which is thicker near the floor, with an iron door against monsters
        for (int z = door - 1; z <= door + 2; z++) {
            this.canvas.fill(new BlockPos(-2, 0, z), new BlockPos(2, 0, z), "smooth_quartz");
            this.canvas.fill(new BlockPos(-2, 1, z), new BlockPos(2, 4, z), StationCanvas.WALL);
            this.canvas.fill(new BlockPos(-1, 1, z), new BlockPos(1, 3, z), StationCanvas.AIR);
        }
        this.canvas.set(0, 0, door, StationCanvas.LAMP);
        this.canvas.fill(new BlockPos(-1, 1, door), new BlockPos(1, 3, door), StationCanvas.WALL);
        this.canvas.set(0, 1, door, "iron_door[facing=south,half=lower,hinge=left,open=false,powered=false]");
        this.canvas.set(0, 2, door, "iron_door[facing=south,half=upper,hinge=left,open=false,powered=false]");
        this.canvas.set(1, 2, door - 1, "stone_button[face=wall,facing=north,powered=false]");
        this.canvas.set(1, 2, door + 1, "stone_button[face=wall,facing=south,powered=false]");

        Stream.of(-3, 3).forEach(z -> {
            this.canvas.set(-6, 1, DOME_Z + z, "orange_bed[facing=west,occupied=false,part=head]");
            this.canvas.set(-5, 1, DOME_Z + z, "orange_bed[facing=west,occupied=false,part=foot]");
        });
        this.canvas.set(6, 1, DOME_Z, "furnace[facing=west,lit=false]");
        this.canvas.set(6, 1, DOME_Z + 2, "stonecutter[facing=west]");
        this.canvas.fill(new BlockPos(-1, 1, DOME_Z + 6), new BlockPos(1, 1, DOME_Z + 6), "bookshelf");
    }
    // endregion
}
