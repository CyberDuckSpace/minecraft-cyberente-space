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

import de.datenente.cyberente.space.moon.station.WingBlueprint.Gate;
import de.datenente.cyberente.space.moon.station.WingBlueprint.Rooms;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.bukkit.Material;
import org.bukkit.block.BlockFace;

/**
 * A wing of a main station and the places where it can be. The first free one is taken; worlds save its door.
 *
 * @param id for its mark on the world
 * @param places the best first
 * @param isExtension whether it begins at the wing before it: without that one it cannot be built
 */
record StationWing(String id, List<Place> places, boolean isExtension) {

    /** Flat ground around the middle of a wing; all of it stands on that or on the ground of the station. */
    static final int RADIUS = 31;

    static final int TRANSITION = 8;

    /** From the door to the middle of the ground. */
    private static final int MIDDLE_X = 20;

    private static final int MOON_WALL = StationBlueprint.ROOM_DISTANCE + StationBlueprint.ROOM_HALF;
    private static final int MOON_NORTH_WALL =
            StationBlueprint.GREENHOUSE_DISTANCE + StationBlueprint.GREENHOUSE_RADIUS;

    /**
     * One place for a wing. Everything is relative to the middle of the station and its floor.
     *
     * @param direction where it leads, away from the station
     * @param gate the middle of its door
     * @param middle of the ground that is levelled for it
     * @param solid what belongs to it, see {@link StationZone.Building}
     */
    record Place(
            BlockFace direction,
            BlockPos gate,
            BlockPos middle,
            Map<BlockPos, String> blocks,
            Map<BlockPos, Material> solid,
            Map<BlockPos, Material> crops) {

        private static Place of(BlockFace direction, BlockPos gate, Gate wall, Rooms rooms, Palette palette) {
            Turn turn = Turn.outwards(direction);
            Map<BlockPos, String> blocks = new HashMap<>(turn.blocks(WingBlueprint.create(wall, rooms, palette), gate));
            // It moves out of the way, as for the tunnel
            boolean isLab = palette == Palette.MOON && direction == BlockFace.EAST;
            if (isLab) blocks.put(TunnelBlueprint.STONECUTTER, StationBlueprint.STONECUTTER);
            BlockPos middle = turn.place(new BlockPos(MIDDLE_X, 0, 0)).plus(gate);
            return new Place(
                    direction, gate, middle, Map.copyOf(blocks), StationZone.solid(blocks), StationZone.crops(blocks));
        }

        /** Where a wing on one side of this one begins: in the outer wall of its room there. */
        private BlockPos sideWall(int side) {
            BlockPos wall = new BlockPos(WingBlueprint.DOME_X, 0, side * WingBlueprint.SIDE_REACH);
            return Turn.outwards(this.direction).place(wall).plus(this.gate);
        }

        /** Whether this column lies on the flat ground of the wing. */
        boolean isGround(int x, int z) {
            int dx = x - this.middle.x();
            int dz = z - this.middle.z();
            return dx * dx + dz * dz <= RADIUS * RADIUS;
        }
    }

    // region Stations
    /** Both wings of the moon station: not in the south, there the garage opens. */
    static final List<StationWing> MOON = List.of(
            onMoon(
                    "wing_supply",
                    new Rooms(RoomStyle.MESS, RoomStyle.WORKSHOP, RoomStyle.STOREROOM),
                    BlockFace.WEST,
                    BlockFace.EAST,
                    BlockFace.NORTH),
            onMoon(
                    "wing_science",
                    new Rooms(RoomStyle.MEDBAY, RoomStyle.CONTROL, RoomStyle.DORMITORY),
                    BlockFace.NORTH,
                    BlockFace.EAST,
                    BlockFace.WEST));

    /** The small station on Mars grows to the south, and from there to one side. */
    static final List<StationWing> MARS = onMars();

    private static StationWing onMoon(String id, Rooms rooms, BlockFace... directions) {
        List<Place> places = Arrays.stream(directions)
                .map(direction -> {
                    boolean north = direction == BlockFace.NORTH;
                    BlockPos gate =
                            Turn.outwards(direction).place(new BlockPos(north ? MOON_NORTH_WALL : MOON_WALL, 0, 0));
                    return Place.of(direction, gate, north ? Gate.DOME : Gate.ROOM, rooms, Palette.MOON);
                })
                .toList();
        return new StationWing(id, places, false);
    }

    private static List<StationWing> onMars() {
        Place living = Place.of(
                BlockFace.SOUTH,
                new BlockPos(0, 0, PadBlueprint.DOME_Z + PadBlueprint.DOME_RADIUS),
                Gate.DOME,
                new Rooms(RoomStyle.GREENHOUSE, RoomStyle.DORMITORY, RoomStyle.MESS),
                Palette.MARS);
        Rooms operations = new Rooms(RoomStyle.WORKSHOP, RoomStyle.CONTROL, RoomStyle.STOREROOM);
        List<Place> beside = List.of(
                Place.of(BlockFace.WEST, living.sideWall(-1), Gate.ROOM, operations, Palette.MARS),
                Place.of(BlockFace.EAST, living.sideWall(1), Gate.ROOM, operations, Palette.MARS));
        return List.of(
                new StationWing("wing_living", List.of(living), false),
                new StationWing("wing_operations", beside, true));
    }
    // endregion

    /** The place with this door. */
    Optional<Place> at(BlockPos gate) {
        return this.places.stream().filter(place -> place.gate().equals(gate)).findFirst();
    }
}
