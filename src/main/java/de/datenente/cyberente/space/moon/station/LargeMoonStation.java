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
import de.datenente.cyberente.space.moon.station.StationSketch.Roof;
import de.datenente.cyberente.space.moon.station.StationWing.Place;
import de.datenente.cyberente.space.moon.station.WingBlueprint.Gate;
import de.datenente.cyberente.space.moon.station.WingBlueprint.Rooms;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.bukkit.block.BlockFace;

/**
 * The large moon station: bright domes for research. In the middle it is the small one, see {@link StationBlueprint}, so
 * everybody stands where they always stood.
 *
 * <pre>
 *                   science wing
 *                        |
 *     solar field   greenhouse   crystal dome
 *                        |            |
 * supply wing -- quarters -- hub -- lab -- (tunnel to the landing pad)
 *                   |    |
 *             observatory garage   landing field
 * </pre>
 */
final class LargeMoonStation {

    private static final int DOME_RADIUS = 9;

    /** North of the lab. */
    static final BlockPos CRYSTALS = new BlockPos(StationBlueprint.ROOM_DISTANCE, 0, -28);

    /** South of the quarters. */
    static final BlockPos OBSERVATORY = new BlockPos(-StationBlueprint.ROOM_DISTANCE, 0, 28);

    private static final List<BlockPos> SMALL_PADS = List.of(new BlockPos(32, 0, 19), new BlockPos(32, 0, 34));
    private static final int PAD_RADIUS = 6;

    /** From one tower to the other. */
    private static final BlockPos SECOND_LASER = new BlockPos(-42, 0, -45);

    private static final int ROOM_WALL = StationBlueprint.ROOM_HALF;

    /** No farther to the east: there begins the ground of the landing pad and its runway. */
    private static final int GROUND = StationBlueprint.RADIUS;

    private static final String FLOOR = "smooth_quartz";
    private static final String PATH = "light_gray_concrete";
    private static final String EDGE = "white_concrete";
    private static final String TINTED = "light_blue_stained_glass";
    private static final String PILLAR = "quartz_pillar[axis=y]";
    private static final String DUCT = AirBlock.DUCT.name().toLowerCase(Locale.ROOT);

    private static final Rooms SUPPLY = new Rooms(RoomStyle.MESS, RoomStyle.WORKSHOP, RoomStyle.STOREROOM);
    private static final Rooms SCIENCE = new Rooms(RoomStyle.MEDBAY, RoomStyle.CONTROL, RoomStyle.DORMITORY);

    private final StationSketch sketch = new StationSketch("birch");
    private final StationCanvas canvas = this.sketch.canvas;

    private LargeMoonStation() {}

    static StationLayout create() {
        LargeMoonStation station = new LargeMoonStation();
        station.canvas.add(StationBlueprint.core());
        station.sketch.rooms.add(StationRooms::inMoonStation);
        station.sketch.rooms.add(StorageRoom.MOON::contains);
        station.crystals();
        station.observatory();
        station.wings();
        station.roofs();
        station.signs();
        station.solarField();
        station.secondLaser();
        station.landingField();
        station.lamps();
        return station.sketch.finish(
                terrain(), StationCanvas.FOUNDATION, List.of(LaserTower.PLACE, LaserTower.PLACE.plus(SECOND_LASER)));
    }

    /** A square around the rooms of the small one, and round ground below the wings. */
    private static Terrain terrain() {
        Area square = Area.rectangle(new BlockPos(-GROUND, 0, -GROUND), new BlockPos(GROUND, 0, GROUND));
        BlockPos supply = west().middle();
        BlockPos science = north().middle();
        Area wings = Area.circle(supply.x(), supply.z(), StationWing.RADIUS)
                .and(Area.circle(science.x(), science.z(), StationWing.RADIUS));
        return Terrain.moon(square.and(wings), MoonStation.TERRAIN.transition());
    }

    // region Wings
    private static Place west() {
        BlockPos gate = new BlockPos(-StationWing.MOON_WALL, 0, 0);
        return Place.of(BlockFace.WEST, gate, Gate.ROOM, SUPPLY, Palette.MOON);
    }

    private static Place north() {
        BlockPos gate = new BlockPos(0, 0, -StationWing.MOON_NORTH_WALL);
        return Place.of(BlockFace.NORTH, gate, Gate.DOME, SCIENCE, Palette.MOON);
    }

    private void wings() {
        this.sketch.wing(west(), SUPPLY);
        this.sketch.wing(north(), SCIENCE);
    }
    // endregion

    // region Domes
    /** Crystals from the ground of the moon grow under blue glass. */
    private void crystals() {
        int x = CRYSTALS.x();
        int z = CRYSTALS.z();
        dome(CRYSTALS, FLOOR);
        replace(CRYSTALS, 1, Map.of(StationCanvas.GLASS, TINTED));
        way(CRYSTALS, BlockFace.SOUTH);
        // The shelves of the lab make room
        this.canvas.fill(
                new BlockPos(x - 1, 1, 1 - ROOM_WALL), new BlockPos(x + 1, 2, 1 - ROOM_WALL), StationCanvas.AIR);

        this.canvas.fill(new BlockPos(x - 2, 0, z - 2), new BlockPos(x + 2, 0, z + 2), "calcite");
        this.canvas.fill(new BlockPos(x - 1, 1, z - 1), new BlockPos(x + 1, 1, z + 1), "amethyst_block");
        this.canvas.fill(new BlockPos(x, 2, z), new BlockPos(x, 4, z), "amethyst_block");
        this.canvas.set(x, 5, z, cluster(BlockFace.UP));
        for (BlockFace side : List.of(BlockFace.NORTH, BlockFace.EAST, BlockFace.SOUTH, BlockFace.WEST)) {
            this.canvas.set(x + side.getModX(), 3, z + side.getModZ(), cluster(side));
            this.canvas.set(x + side.getModX(), 2, z + side.getModZ(), "amethyst_block");
        }
        for (int dx : new int[] {-1, 1}) {
            for (int dz : new int[] {-1, 1}) this.canvas.set(x + dx, 2, z + dz, cluster(BlockFace.UP));
        }
        bench(x - 6, z, BlockFace.EAST);
        bench(x + 6, z, BlockFace.WEST);
        this.canvas.fill(new BlockPos(x - 2, 1, z - 7), new BlockPos(x + 2, 1, z - 7), "bookshelf");
        this.canvas.set(x, 2, z - 7, "potted_fern");
    }

    private static String cluster(BlockFace facing) {
        return "amethyst_cluster[facing=" + StationSketch.name(facing) + ",waterlogged=false]";
    }

    /** A table to work at along the shell, with a seat in front. */
    private void bench(int x, int z, BlockFace room) {
        this.canvas.fill(new BlockPos(x, 1, z - 2), new BlockPos(x, 1, z + 2), FLOOR);
        this.canvas.set(x, 2, z - 2, "brewing_stand");
        this.canvas.set(x, 2, z, "amethyst_block");
        this.canvas.set(x, 2, z + 2, "potted_azalea_bush");
        String back = StationSketch.name(room);
        this.canvas.set(
                x + 2 * room.getModX(),
                1,
                z,
                "smooth_quartz_stairs[facing=" + back + ",half=bottom,shape=straight,waterlogged=false]");
    }

    /** A dark dome with a slit for the telescope, and the stars in its floor. */
    private void observatory() {
        int x = OBSERVATORY.x();
        int z = OBSERVATORY.z();
        dome(OBSERVATORY, "blue_concrete");
        replace(OBSERVATORY, 2, Map.of(StationCanvas.GLASS, StationCanvas.WALL));
        int inner = (DOME_RADIUS - 1) * (DOME_RADIUS - 1);
        int outer = DOME_RADIUS * DOME_RADIUS;
        for (int dx = -DOME_RADIUS; dx <= 2; dx++) {
            for (int y = 3; y <= DOME_RADIUS; y++) {
                for (int dz = -1; dz <= 1; dz++) {
                    int distance = dx * dx + y * y + dz * dz;
                    if (distance > inner && distance <= outer) this.canvas.set(x + dx, y, z + dz, StationCanvas.GLASS);
                }
            }
        }
        way(OBSERVATORY, BlockFace.NORTH);
        telescope(x, z);
        for (int[] star :
                new int[][] {{-5, -3}, {-3, 4}, {-2, -6}, {2, 5}, {4, -2}, {5, 3}, {6, 0}, {-6, 1}, {1, -3}}) {
            this.canvas.set(x + star[0], 0, z + star[1], "white_concrete");
        }
        this.canvas.fill(new BlockPos(x - 2, 1, z + 6), new BlockPos(x + 2, 1, z + 6), FLOOR);
        this.canvas.fill(new BlockPos(x - 2, 2, z + 7), new BlockPos(x + 2, 3, z + 7), "black_concrete");
        this.canvas.set(x, 2, z + 7, StationCanvas.LAMP);
        this.canvas.set(x - 2, 2, z + 6, "potted_fern");
        this.canvas.set(x + 5, 1, z + 4, "cartography_table");
        this.canvas.set(x + 5, 1, z - 4, "lectern[facing=west,has_book=false,powered=false]");
    }

    /** It looks up to the west. */
    private void telescope(int x, int z) {
        this.canvas.fill(new BlockPos(x, 1, z - 1), new BlockPos(x + 2, 1, z + 1), "gray_concrete");
        this.canvas.fill(new BlockPos(x + 1, 2, z), new BlockPos(x + 1, 3, z), "iron_block");
        int[] heights = {3, 3, 4, 4, 5, 5};
        for (int step = 0; step < heights.length; step++) {
            String tube = step == heights.length - 1 ? TINTED : step % 2 == 0 ? "iron_block" : "white_concrete";
            this.canvas.set(x + 2 - step, heights[step], z, tube);
        }
        this.canvas.set(x + 3, 3, z, "lightning_rod[facing=east,powered=false,waterlogged=false]");
    }

    private void dome(BlockPos middle, String floor) {
        this.canvas.dome(middle.x(), middle.z(), DOME_RADIUS, floor);
        this.sketch.rooms.dome(middle, DOME_RADIUS);
    }

    private void replace(BlockPos dome, int from, Map<String, String> materials) {
        this.canvas.replace(
                dome.plus(new BlockPos(-DOME_RADIUS, from, -DOME_RADIUS)),
                dome.plus(new BlockPos(DOME_RADIUS, DOME_RADIUS, DOME_RADIUS)),
                materials);
    }

    /** From a dome into the room beside the hub, with a duct for the air beside its middle. */
    private void way(BlockPos dome, BlockFace direction) {
        int end = Math.abs(dome.z()) - ROOM_WALL;
        this.canvas.corridor(dome.x(), dome.z(), direction, DOME_RADIUS - 1, end, FLOOR);
        BlockPos room = new BlockPos(dome.x(), 0, dome.z() + direction.getModZ() * end);
        this.sketch.rooms.box(
                new BlockPos(room.x() - 2, 0, room.z()),
                new BlockPos(room.x() + 2, 0, dome.z()),
                StationCanvas.CORRIDOR_ROOF);
        int from = Math.min(0, dome.z() - direction.getModZ() * 3);
        int to = Math.max(0, dome.z() - direction.getModZ() * 3);
        this.canvas.fill(new BlockPos(dome.x() + 1, 0, from), new BlockPos(dome.x() + 1, 0, to), DUCT);
    }
    // endregion

    private void signs() {
        int hub = StationBlueprint.HUB_RADIUS - 2;
        this.sketch.sign(new BlockPos(0, 4, -hub), BlockFace.SOUTH, "station.sign.science");
        this.sketch.sign(new BlockPos(hub, 4, 0), BlockFace.WEST, "station.sign.lab");
        this.sketch.sign(new BlockPos(0, 4, hub), BlockFace.NORTH, "station.sign.garage");
        this.sketch.sign(new BlockPos(-hub, 4, 0), BlockFace.EAST, "station.sign.quarters");
        int wall = ROOM_WALL - 1;
        int lab = StationBlueprint.ROOM_DISTANCE;
        this.sketch.sign(new BlockPos(lab, 4, -wall), BlockFace.SOUTH, "station.sign.crystals");
        this.sketch.sign(new BlockPos(lab + wall, 4, 0), BlockFace.WEST, "station.sign.landing");
        this.sketch.sign(new BlockPos(-lab, 4, wall), BlockFace.NORTH, "station.sign.observatory");
        this.sketch.sign(new BlockPos(-lab - wall, 4, 0), BlockFace.EAST, "station.sign.supply");
    }

    // region Outside
    /** A blue line around the roofs, light from above, and a machine for the air. */
    private void roofs() {
        List<Roof> roofs = new ArrayList<>(this.sketch.roofs());
        int distance = StationBlueprint.ROOM_DISTANCE;
        for (BlockPos room :
                List.of(new BlockPos(distance, 0, 0), new BlockPos(-distance, 0, 0), new BlockPos(0, 0, distance))) {
            roofs.add(new Roof(room.up(StationBlueprint.ROOM_ROOF), ROOM_WALL));
        }
        for (Roof roof : roofs) {
            BlockPos middle = roof.middle();
            this.sketch.edge(roof, step -> "smooth_quartz_slab[type=bottom,waterlogged=false]");
            int inner = roof.half() - 2;
            for (int along = -inner; along <= inner; along++) {
                for (int side : new int[] {-inner, inner}) {
                    line(middle.plus(new BlockPos(along, 0, side)));
                    line(middle.plus(new BlockPos(side, 0, along)));
                }
            }
            this.canvas.replace(
                    middle.plus(new BlockPos(-2, 0, -2)),
                    middle.plus(new BlockPos(2, 0, 2)),
                    Map.of(StationCanvas.WALL, TINTED));
            BlockPos machine = middle.plus(new BlockPos(inner - 2, 1, inner - 2));
            this.canvas.fill(machine, machine.plus(new BlockPos(1, 0, 1)), "iron_block");
            this.canvas.set(
                    machine.x(), machine.y() + 1, machine.z(), "iron_trapdoor[facing=north,half=bottom,open=false]");
        }
    }

    private void line(BlockPos pos) {
        this.canvas.replace(pos, pos, Map.of(StationCanvas.WALL, "light_blue_concrete"));
    }

    private void solarField() {
        for (int x : new int[] {-39, -31, -20}) {
            for (int z : new int[] {-37, -29, -21, -13}) {
                // There stands the second tower
                boolean isTaken = x == -20 && z == -29;
                if (!isTaken) StationBlueprint.addSolarPanels(this.canvas, x, z);
            }
        }
    }

    /** Between the wings, which the first one does not reach. */
    private void secondLaser() {
        StationCanvas tower = new StationCanvas();
        LaserTower.addTo(tower);
        tower.blocks().forEach((pos, block) -> {
            BlockPos place = pos.plus(SECOND_LASER);
            this.canvas.set(place.x(), place.y(), place.z(), block);
        });
    }

    /** Two small pads beside the garage, with a lit way to the tower. */
    private void landingField() {
        for (BlockPos pad : SMALL_PADS) {
            for (int x = -PAD_RADIUS; x <= PAD_RADIUS; x++) {
                for (int z = -PAD_RADIUS; z <= PAD_RADIUS; z++) {
                    double distance = Math.hypot(x, z);
                    if (distance <= PAD_RADIUS + 0.4)
                        this.canvas.set(pad.x() + x, 0, pad.z() + z, paint(x, z, distance));
                }
            }
        }
        int drive = StationBlueprint.ROOM_DISTANCE + ROOM_WALL + 2;
        path(4, drive - 1, 24, drive + 1);
        path(21, 19, 23, drive - 2);
        path(24, 33, 26, 35);
        path(24, 18, 26, 20);
        path(15, 21, 20, 22);
    }

    private static String paint(int x, int z, double distance) {
        if (distance > PAD_RADIUS - 0.6) return (x + z) % 3 == 0 ? StationCanvas.LAMP : "yellow_concrete";
        if (x == 0 && z == 0) return StationCanvas.LAMP;
        boolean isCross = x == 0 || z == 0;
        if (isCross && distance <= 3) return "white_concrete";
        return distance > 3 && distance <= 4.2 ? "light_blue_concrete" : "gray_concrete";
    }

    private void path(int west, int north, int east, int south) {
        for (int x = west; x <= east; x++) {
            for (int z = north; z <= south; z++) {
                boolean isLamp = Math.floorMod(x, 6) == 0 && Math.floorMod(z, 6) == 5;
                BlockPos pos = new BlockPos(x, 0, z);
                this.canvas.fillFree(pos, pos, isLamp ? StationCanvas.LAMP : (x + z) % 7 == 0 ? EDGE : PATH);
            }
        }
    }

    private void lamps() {
        int[][] posts = {
            {5, 43},
            {-5, 43},
            {25, 42},
            {24, 24},
            {24, 29},
            {-15, -15},
            {15, -15},
            {-15, 20},
            {20, -36},
            {20, -20},
            {-42, -8},
            {-42, 16},
            {-18, 34},
            {-20, 42},
            {-42, 42},
            {41, -10},
            {41, 11},
            {41, -41},
            {-14, -44},
            {14, -44},
        };
        for (int[] post : posts) this.sketch.lamp(post[0], post[1], PILLAR, StationCanvas.LAMP);
        antenna(-18, 22);
    }

    /** A dish that listens to the sky. */
    private void antenna(int x, int z) {
        this.canvas.fill(new BlockPos(x - 1, 0, z - 1), new BlockPos(x + 1, 1, z + 1), "gray_concrete");
        this.canvas.fill(new BlockPos(x, 2, z), new BlockPos(x, 4, z), "iron_block");
        int radius = 4;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                double distance = Math.hypot(dx, dz);
                if (distance > radius + 0.3) continue;
                this.canvas.set(x + dx, distance > 3.4 ? 7 : distance > 1.5 ? 6 : 5, z + dz, "white_concrete");
            }
        }
        this.canvas.fill(new BlockPos(x, 6, z), new BlockPos(x, 8, z), "end_rod[facing=up]");
        this.canvas.set(x, 9, z, "redstone_lamp[lit=true]");
    }
    // endregion
}
