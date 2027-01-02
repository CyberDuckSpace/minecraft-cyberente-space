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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The second ring around the lobby: four ways lead there over the docks, and each ends at one more dock. Between them are places
 * with a bench to look at the stars.
 */
final class OuterRingBlueprint {

    /** The middle of the ring. */
    static final int RING_RADIUS = 63;

    /** Where it begins. */
    static final int INNER = RING_RADIUS - LobbyBlueprint.WALK_HALF_WIDTH;

    static final int OUTER = RING_RADIUS + LobbyBlueprint.WALK_HALF_WIDTH;

    /** The docks touch the ring from outside, as the inner ones do. */
    static final int DOCK_DISTANCE = RING_RADIUS + LobbyBlueprint.DOCK_RADIUS;

    /** Everything fits into this distance from the center. */
    static final int RADIUS = DOCK_DISTANCE + LobbyBlueprint.DOCK_RADIUS;

    private static final int CIRCLE_RADIUS = 4;

    private static final int LOOKOUT_RADIUS = 4;

    private static final String FLOOR = "smooth_quartz";
    private static final String RING_FLOOR = "light_gray_concrete";
    private static final String LINE = "gray_concrete";
    private static final String KEEL = "gray_concrete";
    private static final int POST_HEIGHT = 2;

    /** One eighth of the lobby each, the others are its mirror images. */
    private static final BlockPos LOOKOUT = new BlockPos(61, 0, 25);

    /** On both edges of the ring, in pairs. */
    private static final List<BlockPos> POSTS =
            List.of(new BlockPos(63, 0, 13), new BlockPos(60, 0, 12), new BlockPos(54, 0, 36), new BlockPos(51, 0, 34));

    private final Map<BlockPos, String> floor = new LinkedHashMap<>();
    private final Map<BlockPos, String> rest = new LinkedHashMap<>();

    private OuterRingBlueprint() {}

    static LobbyPart create() {
        OuterRingBlueprint ring = new OuterRingBlueprint();
        ring.ring();
        for (boolean isSwapped : new boolean[] {false, true}) {
            for (int x : new int[] {-1, 1}) {
                for (int z : new int[] {-1, 1}) {
                    Eighth eighth = new Eighth(x, z, isSwapped);
                    ring.lookout(eighth);
                    POSTS.forEach(post -> ring.post(eighth.at(post.x(), 1, post.z())));
                }
            }
        }
        for (LobbyBlueprint.Dock dock : LobbyBlueprint.DOCKS) {
            ring.dock(dock);
            ring.walkway(dock);
        }
        // The ring and the docks of before
        ring.floor.keySet().removeAll(LobbyBlueprint.create().keySet());
        return new LobbyPart(ring.floor, ring.rest, List.of());
    }

    /** Standing in the middle of each dock, in the order of {@link LobbyBlueprint#DOCKS}. */
    static List<BlockPos> docks() {
        return LobbyBlueprint.DOCKS.stream()
                .map(dock -> dock.at(DOCK_DISTANCE, 0, 1))
                .toList();
    }

    /** Mirrors what is between the east and the south-east into another eighth. */
    private record Eighth(int x, int z, boolean isSwapped) {

        BlockPos at(int along, int y, int side) {
            return this.isSwapped
                    ? new BlockPos(this.x * side, y, this.z * along)
                    : new BlockPos(this.x * along, y, this.z * side);
        }

        /** Towards the middle of the lobby. */
        String inwards() {
            if (this.isSwapped) return this.z > 0 ? "north" : "south";
            return this.x > 0 ? "west" : "east";
        }
    }

    // region Parts
    private void ring() {
        for (int x = -OUTER; x <= OUTER; x++) {
            for (int z = -OUTER; z <= OUTER; z++) {
                int flat = x * x + z * z;
                if (flat < INNER * INNER || flat > OUTER * OUTER) continue;
                double away = Math.abs(Math.sqrt(flat) - RING_RADIUS);
                floor(x, z, away < 0.5 ? LINE : RING_FLOOR);
                if (away <= 1) this.rest.put(new BlockPos(x, -1, z), KEEL);
            }
        }
    }

    private void lookout(Eighth eighth) {
        BlockPos middle = eighth.at(LOOKOUT.x(), 0, LOOKOUT.z());
        disc(middle, LOOKOUT_RADIUS, (x, z) -> {
            BlockPos pos = new BlockPos(x, 0, z);
            if (x * x + z * z > OUTER * OUTER) this.floor.put(pos, StationCanvas.withLamps(x, z, FLOOR));
        });
        disc(middle, LOOKOUT_RADIUS - 2, (x, z) -> this.rest.put(new BlockPos(x, -1, z), KEEL));
        int bench = LOOKOUT.x() + 2;
        for (int side = -1; side <= 1; side++) {
            this.rest.put(
                    eighth.at(bench, 1, LOOKOUT.z() + side), "smooth_quartz_stairs[facing=" + eighth.inwards() + "]");
        }
        for (int side : new int[] {-2, 2}) {
            this.rest.put(eighth.at(bench, 1, LOOKOUT.z() + side), "chiseled_quartz_block");
            this.rest.put(eighth.at(bench, 2, LOOKOUT.z() + side), "flowering_azalea_leaves[persistent=true]");
        }
    }

    private void post(BlockPos foot) {
        for (int y = 0; y < POST_HEIGHT; y++) this.rest.put(foot.up(y), Hall.PILLAR);
        this.rest.put(foot.up(POST_HEIGHT), StationCanvas.LAMP);
    }

    private void dock(LobbyBlueprint.Dock dock) {
        BlockPos center = dock.at(DOCK_DISTANCE, 0, 0);
        disc(center, LobbyBlueprint.DOCK_RADIUS, (x, z) -> {
            int dx = x - center.x();
            int dz = z - center.z();
            int flat = dx * dx + dz * dz;
            boolean isCircle =
                    flat > (CIRCLE_RADIUS - 1) * (CIRCLE_RADIUS - 1) && flat <= CIRCLE_RADIUS * CIRCLE_RADIUS;
            if (isCircle) this.floor.put(new BlockPos(x, 0, z), dock.color());
            else floor(x, z, FLOOR);
        });
        this.floor.put(center, StationCanvas.LAMP);
        disc(center, CIRCLE_RADIUS, (x, z) -> this.rest.put(new BlockPos(x, -1, z), KEEL));
        disc(center, CIRCLE_RADIUS - 2, (x, z) -> this.rest.put(new BlockPos(x, -2, z), KEEL));
    }

    /** From the inner dock, with its colored line, to the circle on the outer one. */
    private void walkway(LobbyBlueprint.Dock dock) {
        int half = LobbyBlueprint.WALK_HALF_WIDTH;
        for (int distance = LobbyBlueprint.DOCK_DISTANCE + 1; distance < DOCK_DISTANCE - CIRCLE_RADIUS; distance++) {
            for (int side = -half; side <= half; side++) {
                BlockPos pos = dock.at(distance, side, 0);
                if (side == 0) floor(pos.x(), pos.z(), dock.color());
                else if (distance < INNER) floor(pos.x(), pos.z(), FLOOR);
                if (Math.abs(side) < half && distance > LobbyBlueprint.RADIUS) this.rest.put(pos.up(-1), KEEL);
            }
        }
    }
    // endregion

    private void floor(int x, int z, String material) {
        this.floor.put(new BlockPos(x, 0, z), StationCanvas.withLamps(x, z, material));
    }

    private static void disc(BlockPos center, int radius, BiConsumerOfInts action) {
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz <= radius * radius) action.accept(center.x() + dx, center.z() + dz);
            }
        }
    }

    @FunctionalInterface
    private interface BiConsumerOfInts {
        void accept(int x, int z);
    }
}
