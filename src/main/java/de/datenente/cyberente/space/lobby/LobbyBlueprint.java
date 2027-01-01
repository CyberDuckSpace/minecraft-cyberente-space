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
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The lobby as block data strings, relative to its center (y = 0 is the floor). North is -Z. A station that floats in
 * the void: a hub under a glass dome, four walkways and a ring around it, with a dock at the end of every walkway.
 *
 * <pre>
 *            dock
 *          ,--+--,
 *   dock -+- hub -+- dock
 *          '--+--'
 *            dock
 * </pre>
 *
 * Pure data without the Bukkit API, so the layout can be tested.
 */
final class LobbyBlueprint {

    static final int HUB_RADIUS = 14;

    /** The middle of the ring. */
    static final int RING_RADIUS = 32;

    /** Half the width of walkways and ring, rails included. */
    static final int WALK_HALF_WIDTH = 2;

    static final int DOCK_RADIUS = 6;

    /** The docks touch the ring from outside. */
    static final int DOCK_DISTANCE = RING_RADIUS + DOCK_RADIUS;

    /** Everything fits into this distance from the center. */
    static final int RADIUS = DOCK_DISTANCE + DOCK_RADIUS;

    /** Every layer of the keel below the hub is this much smaller. */
    private static final int KEEL_STEP = 3;

    private static final int KEEL_LAYERS = 4;

    /** The highest and the lowest block: antenna and keel of the hub. */
    static final int TOP = HUB_RADIUS + 3;

    static final int BOTTOM = -KEEL_LAYERS - 2;

    /** Where players appear: standing in the middle of the hub. */
    static final BlockPos SPAWN = new BlockPos(0, 1, 0);

    /** The shopkeeper stands beside a pillar, between two walkways, and looks at the spawn. */
    static final BlockPos SHOP = new BlockPos(-7, 1, 5);

    static final float SHOP_YAW = -125f;

    /** Who buys from players, on the other side of the pillar. */
    static final BlockPos BUYER = new BlockPos(-5, 1, 7);

    static final float BUYER_YAW = -145f;

    /** Beside the other pillars. Who sells flags takes the first one players have left free. */
    static final List<BlockPos> FLAG_SHOP =
            List.of(new BlockPos(-7, 1, -5), new BlockPos(-5, 1, -7), new BlockPos(7, 1, -5), new BlockPos(5, 1, -7));

    /** On the side where the flags usually are not. */
    static final List<BlockPos> LUCKY_GUIDE = List.of(new BlockPos(7, 1, -5), new BlockPos(5, 1, -7));

    /** The mission leader stands on the ring around the spawn, beside the walkways, and looks at the spawn. */
    static final BlockPos LEADER = new BlockPos(5, 1, 5);

    static final float LEADER_YAW = 135f;

    /** North, east, south and west; the color leads from the hub to the dock. */
    static final List<Dock> DOCKS = List.of(
            new Dock(0, -1, "light_blue_concrete"),
            new Dock(1, 0, "lime_concrete"),
            new Dock(0, 1, "orange_concrete"),
            new Dock(-1, 0, "magenta_concrete"));

    static final String RAIL = "light_blue_stained_glass";

    private static final String FLOOR = "smooth_quartz";
    private static final String RING_FLOOR = "light_gray_concrete";
    private static final String PILLAR = "quartz_pillar[axis=y]";
    private static final String KEEL = "gray_concrete";

    /** The ring in the floor around the spawn; the colored lines start behind it. */
    private static final int SPAWN_RING = 6;

    /** The colored circle on a dock. */
    private static final int CIRCLE_RADIUS = 4;

    private static final int DOOR_HEIGHT = 3;
    private static final int PILLAR_OFFSET = 8;
    private static final int PILLAR_HEIGHT = 5;

    private final StationCanvas canvas = new StationCanvas();

    private LobbyBlueprint() {}

    /**
     * A landing place at the end of a walkway; above it is nothing, so that ships can stop there.
     *
     * @param directionX -1, 0 or 1; the other direction is 0 then
     * @param color the line in the floor that leads there
     */
    record Dock(int directionX, int directionZ, String color) {

        /** The floor block in the middle of the dock. */
        BlockPos center() {
            return at(DOCK_DISTANCE, 0, 0);
        }

        /** A place this far from the center of the lobby and this far to the side of the walkway. */
        BlockPos at(int distance, int side, int y) {
            return new BlockPos(
                    this.directionX * distance + Math.abs(this.directionZ) * side,
                    y,
                    this.directionZ * distance + Math.abs(this.directionX) * side);
        }
    }

    /** All blocks of the lobby; air is left out, around it is nothing anyway. */
    static Map<BlockPos, String> create() {
        LobbyBlueprint lobby = new LobbyBlueprint();
        lobby.hub();
        lobby.ring();
        for (Dock dock : DOCKS) {
            lobby.dock(dock);
            lobby.walkway(dock);
        }
        lobby.rails();
        Map<BlockPos, String> blocks = new LinkedHashMap<>(lobby.canvas.blocks());
        blocks.values().removeIf(StationCanvas.AIR::equals);
        return Collections.unmodifiableMap(blocks);
    }

    // region Hub
    private void hub() {
        this.canvas.dome(0, 0, HUB_RADIUS, FLOOR);
        int inner = (SPAWN_RING - 1) * (SPAWN_RING - 1);
        int outer = SPAWN_RING * SPAWN_RING;
        for (int x = -SPAWN_RING; x <= SPAWN_RING; x++) {
            for (int z = -SPAWN_RING; z <= SPAWN_RING; z++) {
                int flat = x * x + z * z;
                if (flat > inner && flat <= outer) {
                    this.canvas.set(x, 0, z, StationCanvas.withLamps(x, z, "cyan_concrete"));
                }
            }
        }
        for (int x : new int[] {-PILLAR_OFFSET, PILLAR_OFFSET}) {
            for (int z : new int[] {-PILLAR_OFFSET, PILLAR_OFFSET}) {
                this.canvas.fill(new BlockPos(x, 1, z), new BlockPos(x, PILLAR_HEIGHT, z), PILLAR);
                this.canvas.set(x, PILLAR_HEIGHT + 1, z, StationCanvas.LAMP);
            }
        }
        antenna();
        keel();
    }

    private void antenna() {
        this.canvas.set(0, HUB_RADIUS, 0, StationCanvas.LAMP);
        this.canvas.fill(new BlockPos(0, HUB_RADIUS + 1, 0), new BlockPos(0, TOP - 1, 0), PILLAR);
        this.canvas.set(0, TOP, 0, "end_rod[facing=up]");
    }

    /** Layers that get smaller below the hub, so it does not look like a plate from the walkways. */
    private void keel() {
        for (int layer = 1; layer <= KEEL_LAYERS; layer++) {
            disc(0, 0, -layer, HUB_RADIUS - KEEL_STEP * layer, KEEL);
        }
        this.canvas.set(0, -KEEL_LAYERS - 1, 0, StationCanvas.LAMP);
        this.canvas.set(0, BOTTOM, 0, "end_rod[facing=down]");
    }
    // endregion

    // region Ways
    private void ring() {
        int inner = (RING_RADIUS - WALK_HALF_WIDTH) * (RING_RADIUS - WALK_HALF_WIDTH);
        int outer = (RING_RADIUS + WALK_HALF_WIDTH) * (RING_RADIUS + WALK_HALF_WIDTH);
        for (int x = -RADIUS; x <= RADIUS; x++) {
            for (int z = -RADIUS; z <= RADIUS; z++) {
                int flat = x * x + z * z;
                if (flat >= inner && flat <= outer) {
                    this.canvas.set(x, 0, z, StationCanvas.withLamps(x, z, RING_FLOOR));
                }
            }
        }
    }

    /** From inside the hub to the ring, with a door in the dome and a colored line from the spawn ring to the dock. */
    private void walkway(Dock dock) {
        for (int distance = HUB_RADIUS - 1; distance <= RING_RADIUS; distance++) {
            for (int side = -WALK_HALF_WIDTH; side <= WALK_HALF_WIDTH; side++) {
                floor(dock.at(distance, side, 0), FLOOR);
            }
        }
        for (int distance = SPAWN_RING + 1; distance < DOCK_DISTANCE - CIRCLE_RADIUS; distance++) {
            floor(dock.at(distance, 0, 0), dock.color());
        }
        // Through the whole shell of the dome, which is thicker near the floor
        for (int distance = HUB_RADIUS - 3; distance <= HUB_RADIUS; distance++) {
            for (int side = 1 - WALK_HALF_WIDTH; side < WALK_HALF_WIDTH; side++) {
                for (int y = 1; y <= DOOR_HEIGHT; y++) {
                    BlockPos pos = dock.at(distance, side, y);
                    this.canvas.set(pos.x(), pos.y(), pos.z(), StationCanvas.AIR);
                }
            }
        }
    }

    private void dock(Dock dock) {
        BlockPos center = dock.center();
        disc(center.x(), center.z(), 0, DOCK_RADIUS, FLOOR);
        int inner = (CIRCLE_RADIUS - 1) * (CIRCLE_RADIUS - 1);
        int outer = CIRCLE_RADIUS * CIRCLE_RADIUS;
        for (int dx = -CIRCLE_RADIUS; dx <= CIRCLE_RADIUS; dx++) {
            for (int dz = -CIRCLE_RADIUS; dz <= CIRCLE_RADIUS; dz++) {
                int flat = dx * dx + dz * dz;
                if (flat > inner && flat <= outer) this.canvas.set(center.x() + dx, 0, center.z() + dz, dock.color());
            }
        }
        this.canvas.set(center.x(), 0, center.z(), StationCanvas.LAMP);
    }

    /** A rail on every floor block at an edge. Doors stay open: they are air already. */
    private void rails() {
        for (BlockPos pos : List.copyOf(this.canvas.blocks().keySet())) {
            if (pos.y() != 0 || !isEdge(pos)) continue;
            if (!this.canvas.blocks().containsKey(new BlockPos(pos.x(), 1, pos.z()))) {
                this.canvas.set(pos.x(), 1, pos.z(), RAIL);
            }
        }
    }

    private boolean isEdge(BlockPos floor) {
        Map<BlockPos, String> blocks = this.canvas.blocks();
        return !blocks.containsKey(new BlockPos(floor.x() + 1, 0, floor.z()))
                || !blocks.containsKey(new BlockPos(floor.x() - 1, 0, floor.z()))
                || !blocks.containsKey(new BlockPos(floor.x(), 0, floor.z() + 1))
                || !blocks.containsKey(new BlockPos(floor.x(), 0, floor.z() - 1));
    }
    // endregion

    private void floor(BlockPos pos, String material) {
        this.canvas.set(pos.x(), pos.y(), pos.z(), StationCanvas.withLamps(pos.x(), pos.z(), material));
    }

    private void disc(int centerX, int centerZ, int y, int radius, String material) {
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz > radius * radius) continue;
                int x = centerX + dx;
                int z = centerZ + dz;
                this.canvas.set(x, y, z, y == 0 ? StationCanvas.withLamps(x, z, material) : material);
            }
        }
    }
}
