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

import de.datenente.cyberente.space.moon.station.StationWing.Place;
import de.datenente.cyberente.space.moon.station.WingBlueprint.Gate;
import de.datenente.cyberente.space.moon.station.WingBlueprint.Rooms;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.block.BlockFace;

/**
 * The large station on Mars: a red fortress behind its landing pad. The dome with leader and shop is the one of the small
 * station, see {@link PadBlueprint}, so everybody stands where they always stood. {@link FortressWall} is around it.
 *
 * <pre>
 *                     landing pad
 *   ------- gate ------- door ------- gate -------
 *   |  (tower, signals)  dome  (tower, tanks)    |
 *   | operations ------- garden ------- garrison |
 *   |  (training)        hall       (parking)    |
 *   -------------------- gate --------------------
 * </pre>
 */
final class MarsFortress {

    /** The outer side of the wall. */
    static final int HALF_WIDTH = 74;

    static final int NORTH = PadBlueprint.DOME_Z - PadBlueprint.DOME_RADIUS;
    static final int SOUTH = 77;

    /** From the wall to the fence around it. */
    static final int FENCE_DISTANCE = 4;

    /** The gates beside the pad, from the middle; the one in the south is in the middle. */
    static final int GATE_X = 26;

    private static final int TRANSITION = 12;

    private static final Rooms LIVING = new Rooms(RoomStyle.GREENHOUSE, RoomStyle.HALL, RoomStyle.MESS);
    private static final Rooms OPERATIONS = new Rooms(RoomStyle.WORKSHOP, RoomStyle.CONTROL, RoomStyle.STOREROOM);
    private static final Rooms GARRISON = new Rooms(RoomStyle.MEDBAY, RoomStyle.DORMITORY, RoomStyle.ARMORY);

    private static final String FLOOR = "polished_granite";
    private static final String PATH = "polished_granite";
    private static final String DARK = "red_nether_bricks";
    private static final String GLASS = "orange_stained_glass";
    private static final String POST = "nether_brick_fence";
    private static final String LANTERN = "shroomlight";

    /** Bright walls become red ones, as everything above the floor. */
    private static final Map<String, String> WALLS =
            Map.of(StationCanvas.WALL, "bricks", StationCanvas.GLASS, GLASS, "quartz_pillar[axis=y]", DARK);

    private static final Map<String, String> TOWER = Map.of(
            "gray_concrete", DARK,
            "light_gray_concrete", "red_terracotta",
            "quartz_pillar[axis=y]", DARK);

    /** From the tower on the moon to those in the yards. */
    private static final List<BlockPos> TOWERS = List.of(new BlockPos(-35, 0, 9), new BlockPos(1, 0, 9));

    private final StationSketch sketch = new StationSketch("acacia");
    private final StationCanvas canvas = this.sketch.canvas;

    private MarsFortress() {}

    static StationLayout create() {
        MarsFortress station = new MarsFortress();
        station.rooms();
        new FortressWall(station.sketch).draw();
        station.towers();
        station.yards();
        station.ways();
        station.signs();
        List<LaserTower.Place> lasers =
                TOWERS.stream().map(LaserTower.PLACE::plus).toList();
        return station.sketch.finish(terrain(), Palette.MARS.ground(), lasers);
    }

    private static Terrain terrain() {
        int edge = FENCE_DISTANCE + 1;
        Area fort = Area.rectangle(
                new BlockPos(-HALF_WIDTH - edge, 0, NORTH - edge), new BlockPos(HALF_WIDTH + edge, 0, SOUTH + edge));
        return Terrain.mars(Area.circle(PadBlueprint.STATION_RADIUS).and(fort), TRANSITION);
    }

    // region Rooms
    private void rooms() {
        this.canvas.add(PadBlueprint.station().blocks());
        this.sketch.rooms.add(StationRooms::inMarsStation);
        this.sketch.rooms.add(StorageRoom.MARS::contains);
        BlockPos door = new BlockPos(0, 0, PadBlueprint.DOME_Z + PadBlueprint.DOME_RADIUS);
        Place living = Place.of(BlockFace.SOUTH, door, Gate.DOME, LIVING, Palette.MARS);
        this.sketch.wing(living, LIVING);
        this.sketch.wing(
                Place.of(BlockFace.WEST, living.sideWall(-1), Gate.ROOM, OPERATIONS, Palette.MARS), OPERATIONS);
        this.sketch.wing(Place.of(BlockFace.EAST, living.sideWall(1), Gate.ROOM, GARRISON, Palette.MARS), GARRISON);
        this.sketch.airlock(new BlockPos(0, 0, door.z() + WingBlueprint.LENGTH), BlockFace.SOUTH);

        BlockPos from = new BlockPos(-HALF_WIDTH, 1, NORTH - 1);
        BlockPos to = new BlockPos(HALF_WIDTH, PadBlueprint.DOME_RADIUS + 2, SOUTH);
        this.canvas.replace(from, to, WALLS);
        // Battlements like those of the wall
        this.sketch.roofs().forEach(roof -> this.sketch.edge(roof, step -> step % 4 < 2 ? DARK : POST));
        this.canvas.replace(from.up(-1), new BlockPos(HALF_WIDTH, 0, SOUTH), Map.of("smooth_quartz", FLOOR));
    }

    private void signs() {
        int south = PadBlueprint.DOME_Z + PadBlueprint.DOME_RADIUS - 2;
        this.sketch.sign(new BlockPos(2, 2, south), BlockFace.NORTH, "station.sign.fortress-rooms");
        this.sketch.sign(new BlockPos(0, 5, NORTH - 1), BlockFace.NORTH, "station.sign.fortress");
    }
    // endregion

    // region Yards
    private void towers() {
        StationCanvas drawn = new StationCanvas();
        LaserTower.addTo(drawn);
        Map<BlockPos, String> tower = new HashMap<>();
        drawn.blocks()
                .forEach((pos, block) -> tower.put(
                        pos,
                        TOWER.getOrDefault(block, block)
                                .replace("quartz_stairs", "red_nether_brick_stairs")
                                .replace("birch", "acacia")));
        for (BlockPos way : TOWERS) {
            tower.forEach((pos, block) -> this.canvas.set(pos.x() + way.x(), pos.y(), pos.z() + way.z(), block));
        }
    }

    private void yards() {
        training();
        parking();
        tanks();
        solarPanels();
    }

    /** Targets behind a line, and straw to hide behind. */
    private void training() {
        this.canvas.fill(new BlockPos(-31, 0, 55), new BlockPos(-12, 0, 69), "red_sand");
        for (int z : new int[] {56, 60, 64, 68}) {
            this.canvas.fill(new BlockPos(-31, 1, z), new BlockPos(-31, 1, z), "hay_block[axis=y]");
            this.canvas.set(-31, 2, z, "target[power=0]");
        }
        this.canvas.fill(new BlockPos(-15, 0, 55), new BlockPos(-15, 0, 69), "white_concrete");
        this.canvas.fill(new BlockPos(-24, 1, 58), new BlockPos(-24, 1, 59), "hay_block[axis=x]");
        this.canvas.fill(new BlockPos(-21, 1, 64), new BlockPos(-21, 2, 65), "hay_block[axis=x]");
        this.canvas.set(-13, 1, 55, "barrel[facing=up,open=false]");
        this.canvas.set(-13, 1, 69, "barrel[facing=up,open=false]");
    }

    /** Marked places for cars. */
    private void parking() {
        this.canvas.fill(new BlockPos(12, 0, 55), new BlockPos(31, 0, 69), "gray_concrete");
        for (int x = 12; x <= 31; x++) {
            for (int z : new int[] {55, 69}) this.canvas.set(x, 0, z, "yellow_concrete");
        }
        for (int x : new int[] {12, 18, 25, 31}) {
            this.canvas.fill(new BlockPos(x, 0, 55), new BlockPos(x, 0, 60), "yellow_concrete");
            this.canvas.fill(new BlockPos(x, 0, 64), new BlockPos(x, 0, 69), "yellow_concrete");
        }
        for (int x : new int[] {15, 28}) this.canvas.set(x, 0, 62, StationCanvas.LAMP);
    }

    /** What the base breathes and burns. */
    private void tanks() {
        for (int z : new int[] {20, 27, 34}) {
            this.canvas.fill(new BlockPos(64, 0, z - 2), new BlockPos(66, 0, z + 2), "gray_concrete");
            this.canvas.fill(new BlockPos(54, 0, z - 2), new BlockPos(60, 0, z + 2), "gray_concrete");
            this.canvas.fill(new BlockPos(55, 1, z - 1), new BlockPos(59, 3, z + 1), "white_terracotta");
            this.canvas.fill(new BlockPos(57, 1, z - 1), new BlockPos(57, 3, z + 1), "orange_terracotta");
            this.canvas.fill(new BlockPos(65, 1, z), new BlockPos(65, 4, z), "copper_block");
            this.canvas.set(65, 5, z, "lightning_rod[facing=up,powered=false,waterlogged=false]");
        }
    }

    private void solarPanels() {
        for (int x : new int[] {-63, -54}) {
            for (int z : new int[] {20, 27, 34}) {
                if (z == 34 && x == -54) continue;
                StationBlueprint.addSolarPanels(this.canvas, x, z);
                this.canvas.fill(new BlockPos(x, 1, z), new BlockPos(x, 3, z), DARK);
            }
        }
    }
    // endregion

    // region Ways
    /** One way along the wall, and from the gates to it; only where nothing stands. */
    private void ways() {
        int west = -HALF_WIDTH + 2;
        int east = HALF_WIDTH - 2;
        path(west, NORTH + 2, -11, NORTH + 3);
        path(19, NORTH + 2, east, NORTH + 3);
        path(west, NORTH + 2, west + 2, SOUTH - 2);
        path(east - 2, NORTH + 2, east, SOUTH - 2);
        path(west, SOUTH - 4, east, SOUTH - 2);
        path(-1, SOUTH - 6, 1, SOUTH - 2);
        for (int side : new int[] {-1, 1}) {
            int middle = side * GATE_X;
            path(middle - 1, NORTH - 8, middle + 1, NORTH + 22);
            path(Math.min(side * 12, middle), NORTH - 8, Math.max(side * 12, middle), NORTH - 6);
            path(Math.min(side * 21, side * 32), 53, Math.max(side * 21, side * 32), 54);
            path(Math.min(side * 32, side * 33), 53, Math.max(side * 32, side * 33), SOUTH - 4);
        }
        lamps();
    }

    private void path(int west, int north, int east, int south) {
        for (int x = west; x <= east; x++) {
            for (int z = north; z <= south; z++) {
                BlockPos pos = new BlockPos(x, 0, z);
                this.canvas.fillFree(pos, pos, StationCanvas.withLamps(x, z / 2, PATH));
            }
        }
    }

    private void lamps() {
        for (int side : new int[] {-1, 1}) {
            for (int z : new int[] {17, 35, 53, 70}) post(side * 68, z);
            for (int x : new int[] {10, 34, 50}) post(side * x, SOUTH - 5);
            post(side * 30, 20);
            post(side * 30, 34);
            post(side * 12, 34);
            post(side * 30, 52);
            post(side * 10, 54);
        }
    }

    private void post(int x, int z) {
        boolean isFree = !this.canvas.blocks().containsKey(new BlockPos(x, 1, z));
        if (isFree) this.sketch.lamp(x, z, POST, LANTERN);
    }
    // endregion
}
