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
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.block.BlockFace;

/**
 * The corner for the games as block data strings, relative to the center of the lobby like {@link LobbyBlueprint}: a terrace between
 * the ring, the southern dock and the {@link RaceCornerBlueprint}. Those who lead to the games stand side by side in front of a
 * wall, each with a panel of its own, and look at the ring.
 *
 * <pre>
 *   ring ------------,
 *   |  terrace       race corner
 *   |  o    o    o   |
 *   +--panels--------'
 * </pre>
 *
 * Pure data without the Bukkit API, so the layout can be tested.
 */
final class GamesCornerBlueprint {

    static final int FROM_X = 13;
    static final int TO_X = 25;

    /** There is the wall. */
    static final int WALL_Z = 41;

    private static final int HOST_Z = WALL_Z - 2;
    private static final int PANEL_HEIGHT = 3;

    /** From the middle of one panel to the next, with a pillar between them. */
    private static final int SPACING = 4;

    private static final String FLOOR = "smooth_quartz";
    private static final String PILLAR = "quartz_pillar[axis=y]";
    private static final String BEAM = "smooth_quartz";

    /** From the west to the east: violet as a Lucky Block, orange and yellow as splashes of paint, a checkered flag. */
    private static final List<List<String>> PANELS = List.of(
            List.of("purple_concrete", "magenta_concrete"),
            List.of("orange_concrete", "yellow_concrete"),
            List.of("black_concrete", "white_concrete"));

    /** Where those who lead to the games stand, in the order of the panels. */
    static final List<BlockPos> HOSTS = List.of(host(0), host(1), host(2));

    /** In the middle above the panels, so high that the marker of the host in front of it does not hide it. */
    static final LobbyText TITLE = LobbyText.on(
            new BlockPos(HOSTS.get(1).x(), PANEL_HEIGHT + 2, WALL_Z - 1),
            BlockFace.NORTH,
            2.9,
            "space-station.wall.games");

    private GamesCornerBlueprint() {}

    private static BlockPos host(int index) {
        return new BlockPos(FROM_X + SPACING / 2 + index * SPACING, 1, HOST_Z);
    }

    /** What the lobby looks like before: with the corner of the races. */
    static Map<BlockPos, String> before() {
        Map<BlockPos, String> blocks = new HashMap<>(LobbyBlueprint.create());
        blocks.putAll(RaceCornerBlueprint.create());
        blocks.values().removeIf(StationCanvas.AIR::equals);
        return blocks;
    }

    /** Only what is not there already; air takes away the rails between the parts. */
    static Map<BlockPos, String> create() {
        Map<BlockPos, String> floor = new LinkedHashMap<>();
        for (int x = FROM_X; x <= TO_X; x++) {
            for (int z = 0; z <= WALL_Z; z++) {
                if (x * x + z * z <= LobbyBlueprint.RING_RADIUS * LobbyBlueprint.RING_RADIUS) continue;
                floor.put(new BlockPos(x, 0, z), StationCanvas.withLamps(x, z, FLOOR));
            }
        }
        for (int index = 0; index < HOSTS.size(); index++) {
            BlockPos feet = HOSTS.get(index);
            floor.put(feet.up(-1), PANELS.get(index).getFirst());
        }
        Map<BlockPos, String> blocks = new LinkedHashMap<>(LobbyAnnex.join(before(), floor));
        wall(blocks);
        return Collections.unmodifiableMap(blocks);
    }

    private static void wall(Map<BlockPos, String> blocks) {
        for (int x = FROM_X; x <= TO_X; x++) {
            int along = x - FROM_X;
            boolean isPillar = along % SPACING == 0;
            for (int y = 1; y <= PANEL_HEIGHT; y++) {
                blocks.put(new BlockPos(x, y, WALL_Z), isPillar ? PILLAR : panel(along, y));
            }
            blocks.put(new BlockPos(x, PANEL_HEIGHT + 1, WALL_Z), isPillar ? StationCanvas.LAMP : BEAM);
        }
        int middle = HOSTS.get(1).x();
        for (int x = middle - 1; x <= middle + 1; x++) blocks.put(new BlockPos(x, PANEL_HEIGHT + 2, WALL_Z), BEAM);
    }

    /** Checkered in the two colors of the panel. */
    private static String panel(int along, int y) {
        List<String> colors = PANELS.get(along / SPACING);
        return colors.get((along + y) % colors.size());
    }
}
