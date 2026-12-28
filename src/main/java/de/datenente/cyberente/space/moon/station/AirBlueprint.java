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

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.bukkit.block.BlockFace;

/**
 * The air generator and the ducts of a base, relative to its middle and floor. They replace parts of the floor, so all of
 * it can also be built into a finished base.
 *
 * @param spots where the generator may stand, the best first; empty if the base only gets ducts
 * @param ducts the lines through the rooms
 */
record AirBlueprint(List<Spot> spots, Set<BlockPos> ducts) {

    /** The ducts lie in the floor beside the middle of the way: there are the lamps. */
    private static final int SIDE = 1;

    /** So far a line reaches to both sides of the door of the tunnel. */
    private static final int AROUND_DOOR = 2;

    /** The lines in the hub end before the fields of the greenhouse, the walls of the rooms and the open garage. */
    private static final int NORTH_END = -26;

    private static final int WALL = StationBlueprint.ROOM_DISTANCE + StationBlueprint.ROOM_HALF;
    private static final int SOUTH_END = StationBlueprint.CORRIDOR_END - 1;

    /** A place for the generator and the ducts from its base to the lines. */
    record Spot(BlockPos generator, List<BlockPos> ducts) {}

    /** The moon station: from the hub into greenhouse, lab, quarters and all corridors. */
    static AirBlueprint moonStation() {
        Set<BlockPos> ducts = new LinkedHashSet<>();
        for (int x = 1 - WALL; x < WALL; x++) ducts.add(new BlockPos(x, 0, SIDE));
        for (int z = NORTH_END; z <= SOUTH_END; z++) ducts.add(new BlockPos(SIDE, 0, z));
        List<Spot> spots = new ArrayList<>();
        for (int x : new int[] {10, -10}) {
            spots.add(new Spot(new BlockPos(x, 1, 4), List.of(new BlockPos(x, 0, 2))));
            spots.add(new Spot(
                    new BlockPos(x, 1, -4),
                    List.of(new BlockPos(x, 0, -2), new BlockPos(x, 0, -1), new BlockPos(x, 0, 0))));
        }
        return new AirBlueprint(List.copyOf(spots), ducts);
    }

    /** The small station has one room, the generator stands in it. */
    static AirBlueprint marsStation() {
        int middle = PadBlueprint.DOME_Z;
        return new AirBlueprint(
                List.of(
                        new Spot(new BlockPos(-3, 1, middle + 1), List.of()),
                        new Spot(new BlockPos(3, 1, middle + 1), List.of()),
                        new Spot(new BlockPos(3, 1, middle - 3), List.of())),
                Set.of());
    }

    /**
     * From the moon station into the tunnel, past its door. In the south the garage lies between them, it is open and
     * hands no air on: there the line starts in the corridor.
     */
    static AirBlueprint tunnel(BlockFace direction) {
        int door = TunnelBlueprint.moduleEnd(direction);
        int start = direction == BlockFace.SOUTH ? SOUTH_END + 1 : door - AROUND_DOOR;
        Set<BlockPos> ducts = new LinkedHashSet<>();
        for (int distance = start; distance <= door + AROUND_DOOR; distance++) {
            int x = direction.getModX() * distance + Math.abs(direction.getModZ()) * SIDE;
            int z = direction.getModZ() * distance + Math.abs(direction.getModX()) * SIDE;
            ducts.add(new BlockPos(x, 0, z));
        }
        ducts.removeAll(moonStation().ducts());
        return new AirBlueprint(List.of(), ducts);
    }
}
