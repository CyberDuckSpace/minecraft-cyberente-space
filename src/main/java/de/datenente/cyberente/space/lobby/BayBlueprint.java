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
package de.datenente.cyberente.space.lobby;

import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.moon.station.StationCanvas;
import java.util.List;
import java.util.Map;

/**
 * The medical bay of the lobby as block data strings, relative to the center of the lobby like {@link LobbyBlueprint}: a
 * room in the free corner between the hub and the northern walkway. A door leads into the hub, a red line from there to
 * the spawn. Healing capsules stand along the northern wall.
 *
 * <pre>
 *   |walk| +-capsules-+
 *   |way | |  arrive  |
 *   |    | +-door-----+
 *   '----+-- hub --
 * </pre>
 *
 * Pure data without the Bukkit API, so the layout can be tested.
 */
final class BayBlueprint {

    static final int CENTER_X = 7;
    static final int CENTER_Z = -19;

    /** From the center to the walls. */
    static final int HALF = 5;

    static final int ROOF = 5;

    /** The door is this wide and leads through the wall of the room and the shell of the dome. */
    static final int DOOR_FROM_X = 3;

    static final int DOOR_TO_X = 4;
    static final int DOOR_HEIGHT = 3;
    static final int DOOR_Z = CENTER_Z + HALF;
    static final int SHELL_Z = DOOR_Z + 1;

    /** Where the red line meets the ring around the spawn. */
    private static final int LINE_END_Z = -6;

    private static final int CAPSULE_Z = CENTER_Z - HALF + 1;
    private static final int CAPSULE_HEIGHT = 2;
    private static final List<Integer> CAPSULES = List.of(4, 6, 8, 10);

    private static final String FLOOR = "smooth_quartz";
    private static final String RED = "red_concrete";
    private static final String KEEL = "gray_concrete";
    private static final String CAPSULE_GLASS = "light_blue_stained_glass";
    private static final String CAPSULE_SEAT = "smooth_quartz_stairs[facing=north]";

    /** Players stand in front of a capsule and look at the door, which is in the south. */
    static final List<BlockPos> ARRIVALS =
            CAPSULES.stream().map(x -> new BlockPos(x, 1, CAPSULE_Z + 2)).toList();

    /** Above the door on both sides: in the hub the name of the room, in the room the way out. */
    static final BlockPos NAME_SIGN = new BlockPos(DOOR_FROM_X, DOOR_HEIGHT + 1, SHELL_Z + 1);

    static final BlockPos EXIT_SIGN = new BlockPos(DOOR_FROM_X, DOOR_HEIGHT + 1, DOOR_Z - 1);

    private final StationCanvas canvas = new StationCanvas();

    private BayBlueprint() {}

    /** All blocks of the room and its door; air is part of it, because it replaces the shell of the dome. */
    static Map<BlockPos, String> create() {
        BayBlueprint bay = new BayBlueprint();
        bay.canvas.room(CENTER_X, CENTER_Z, HALF, ROOF, FLOOR);
        bay.keel();
        bay.capsules();
        bay.cross();
        bay.door();
        return bay.canvas.blocks();
    }

    private void keel() {
        int half = HALF - 1;
        this.canvas.fill(
                new BlockPos(CENTER_X - half, -1, CENTER_Z - half),
                new BlockPos(CENTER_X + half, -1, CENTER_Z + half),
                KEEL);
    }

    /** Niches with a seat between glass walls, lit from above. */
    private void capsules() {
        for (int x = CENTER_X - HALF + 1; x < CENTER_X + HALF; x++) {
            boolean capsule = CAPSULES.contains(x);
            if (capsule) this.canvas.set(x, 1, CAPSULE_Z, CAPSULE_SEAT);
            else
                this.canvas.fill(
                        new BlockPos(x, 1, CAPSULE_Z), new BlockPos(x, CAPSULE_HEIGHT, CAPSULE_Z), CAPSULE_GLASS);
            this.canvas.set(x, CAPSULE_HEIGHT + 1, CAPSULE_Z, capsule ? StationCanvas.LAMP : StationCanvas.WALL);
        }
    }

    /** On the floor in the middle of the room. */
    private void cross() {
        for (int offset = -1; offset <= 1; offset++) {
            this.canvas.set(CENTER_X + offset, 0, CENTER_Z + 1, RED);
            this.canvas.set(CENTER_X, 0, CENTER_Z + 1 + offset, RED);
        }
    }

    private void door() {
        // The shell of the dome is round: a straight frame closes the gaps to the wall of the room
        this.canvas.fill(
                new BlockPos(DOOR_FROM_X - 1, 1, SHELL_Z),
                new BlockPos(DOOR_TO_X + 1, DOOR_HEIGHT + 1, SHELL_Z),
                StationCanvas.WALL);
        this.canvas.fill(
                new BlockPos(DOOR_FROM_X, 1, DOOR_Z), new BlockPos(DOOR_TO_X, DOOR_HEIGHT, SHELL_Z), StationCanvas.AIR);
        for (int z = DOOR_Z - 1; z <= LINE_END_Z; z++) {
            this.canvas.set(DOOR_FROM_X, 0, z, StationCanvas.withLamps(DOOR_FROM_X, z, RED));
        }
        sign(NAME_SIGN, "south");
        sign(EXIT_SIGN, "north");
    }

    private void sign(BlockPos pos, String facing) {
        this.canvas.set(pos.x(), pos.y(), pos.z(), "birch_wall_sign[facing=" + facing + "]");
    }
}
