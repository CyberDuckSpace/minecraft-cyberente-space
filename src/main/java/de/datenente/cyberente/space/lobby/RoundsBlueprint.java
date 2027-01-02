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
import org.bukkit.block.BlockFace;

/**
 * The terrace for rounds with a stake, on the other side of the {@link RaceCornerBlueprint} than the {@link GamesCornerBlueprint}: a die
 * in the floor and a wall with three panels, the last one free for another game. And the way from the races to the outer ring.
 */
final class RoundsBlueprint {

    static final int FROM_Z = 13;
    static final int TO_Z = 25;

    /** There is the wall. */
    static final int WALL_X = 41;

    private static final int PANEL_HEIGHT = 3;

    /** From the middle of one panel to the next, with a pillar between them. */
    private static final int SPACING = 4;

    private static final int DIE_X = 36;
    private static final int DIE_Z = (FROM_Z + TO_Z) / 2;
    private static final int DIE_HALF = 3;

    /** Half the width of the way, rails included. */
    private static final int WAY = 2;

    private static final String FLOOR = "smooth_quartz";
    private static final String BEAM = "smooth_quartz";

    private static final List<List<String>> PANELS = List.of(
            List.of("red_concrete", "white_concrete"),
            List.of("green_concrete", "lime_concrete"),
            List.of("light_gray_concrete", "light_gray_concrete"));

    /** The middle of the three blocks on top of the wall. */
    private static final BlockPos TOP = new BlockPos(WALL_X, PANEL_HEIGHT + 2, DIE_Z);

    /** On them and on the beam below, above the board. */
    static final LobbyText TITLE = LobbyText.on(
                    TOP.plus(new BlockPos(-1, 0, 0)), BlockFace.WEST, 2.9, "space-station.wall.rounds")
            .moved(0, -0.5, 0)
            .withHeight(1.9);

    /** In front of the middle panel. */
    static final BlockPos BOARD = new BlockPos(WALL_X - 1, 1, DIE_Z);

    private RoundsBlueprint() {}

    static LobbyPart create() {
        Map<BlockPos, String> floor = new LinkedHashMap<>();
        Map<BlockPos, String> races = RaceCornerBlueprint.create();
        int ring = LobbyBlueprint.RING_RADIUS + LobbyBlueprint.WALK_HALF_WIDTH;
        for (int x = 0; x <= WALL_X; x++) {
            for (int z = FROM_Z; z <= TO_Z; z++) {
                BlockPos pos = new BlockPos(x, 0, z);
                if (x * x + z * z > ring * ring && !races.containsKey(pos)) floor.put(pos, floor(x, z));
            }
        }
        Map<BlockPos, String> rest = new LinkedHashMap<>();
        wall(rest);
        for (int z : new int[] {FROM_Z + 1, TO_Z - 1}) {
            rest.put(new BlockPos(WALL_X - 1, 1, z), "chiseled_quartz_block");
            rest.put(new BlockPos(WALL_X - 1, 2, z), "flowering_azalea_leaves[persistent=true]");
        }
        return new LobbyPart(floor, rest, List.of(TITLE));
    }

    /** From behind the car of the races. */
    static LobbyPart way() {
        Map<BlockPos, String> floor = new LinkedHashMap<>();
        Map<BlockPos, String> races = RaceCornerBlueprint.create();
        int inner = OuterRingBlueprint.INNER;
        for (int x = RaceCornerBlueprint.CENTER; x < inner; x++) {
            for (int z = Math.max(RaceCornerBlueprint.CENTER, x - WAY); z <= x + WAY; z++) {
                BlockPos pos = new BlockPos(x, 0, z);
                if (x * x + z * z >= inner * inner || races.containsKey(pos)) continue;
                boolean isDark = Math.floorMod(x + z, 2) == 0;
                floor.put(pos, StationCanvas.withLamps(x, z, x != z ? FLOOR : isDark ? "black_concrete" : FLOOR));
            }
        }
        return new LobbyPart(floor, Map.of(), List.of());
    }

    /** A die that shows five. */
    private static String floor(int x, int z) {
        int dx = Math.abs(x - DIE_X);
        int dz = Math.abs(z - DIE_Z);
        if (Math.max(dx, dz) > DIE_HALF) return StationCanvas.withLamps(x, z, FLOOR);
        boolean isDot = dx == dz && dx % 2 == 0;
        return isDot ? "black_concrete" : "white_concrete";
    }

    private static void wall(Map<BlockPos, String> rest) {
        for (int z = FROM_Z; z <= TO_Z; z++) {
            int along = z - FROM_Z;
            boolean isPillar = along % SPACING == 0;
            for (int y = 1; y <= PANEL_HEIGHT; y++) {
                rest.put(new BlockPos(WALL_X, y, z), isPillar ? Hall.PILLAR : panel(along, y));
            }
            rest.put(new BlockPos(WALL_X, PANEL_HEIGHT + 1, z), isPillar ? StationCanvas.LAMP : BEAM);
        }
        for (int z = TOP.z() - 1; z <= TOP.z() + 1; z++) rest.put(new BlockPos(WALL_X, TOP.y(), z), BEAM);
    }

    private static String panel(int along, int y) {
        List<String> colors = PANELS.get(along / SPACING);
        return colors.get((along + y) % colors.size());
    }
}
