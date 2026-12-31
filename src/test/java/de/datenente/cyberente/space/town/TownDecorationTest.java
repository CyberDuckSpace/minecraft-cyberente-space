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
package de.datenente.cyberente.space.town;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.TestMessages;
import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.town.TownLayout.Kind;
import de.datenente.cyberente.space.town.TownLayout.Movement;
import de.datenente.cyberente.space.town.build.TownBlueprint;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/** Signs, roofs, pipes and cables of the town: they hold somewhere and are in nobody's way. */
class TownDecorationTest {

    private static final TownBlueprint TOWN = TownBlueprint.create();
    private static final Pattern ON_WALL = Pattern.compile(".*_wall_(?:sign|banner)\\[facing=(\\w+).*");

    private static final Pattern BRIDGE = Pattern.compile("stone_brick.*|polished_granite");

    private static final Map<String, BlockPos> BEHIND = Map.of(
            "north", new BlockPos(0, 0, 1),
            "south", new BlockPos(0, 0, -1),
            "east", new BlockPos(-1, 0, 0),
            "west", new BlockPos(1, 0, 0));

    private static String at(BlockPos pos) {
        return TOWN.blocks().getOrDefault(pos, "air");
    }

    private static boolean isEmpty(BlockPos pos) {
        return at(pos).equals("air");
    }

    private static BlockPos spot(String id) {
        return TOWN.layout().spot(id).orElseThrow().feet();
    }

    @Test
    void everySignHasItsText() {
        Messages messages = TestMessages.bundled();
        Set<BlockPos> signs = new HashSet<>();
        TOWN.blocks().forEach((pos, block) -> {
            if (block.contains("_sign[")) signs.add(pos);
        });
        assertEquals(signs, TOWN.signs().keySet());
        for (String text : TOWN.signs().values()) {
            assertTrue(messages.keys().contains(text), text);
            assertTrue(messages.rawLines(text).size() <= 4, text);
        }
    }

    @Test
    void whatHangsOnAWallHasOne() {
        TOWN.blocks().forEach((pos, block) -> {
            Matcher wall = ON_WALL.matcher(block);
            if (wall.matches()) assertFalse(isEmpty(pos.plus(BEHIND.get(wall.group(1)))), block + " " + pos);
        });
    }

    /** Also over corners, like the branches of a tree. */
    @Test
    void nothingFloats() {
        Set<BlockPos> missing = new HashSet<>(TOWN.blocks().keySet());
        missing.removeIf(TownDecorationTest::isEmpty);
        ArrayDeque<BlockPos> next =
                new ArrayDeque<>(missing.stream().filter(pos -> pos.y() == 0).toList());
        next.forEach(missing::remove);
        while (!next.isEmpty()) {
            BlockPos pos = next.remove();
            for (int i = 0; i < 27; i++) {
                BlockPos beside = pos.plus(new BlockPos(i % 3 - 1, i / 3 % 3 - 1, i / 9 - 1));
                if (missing.remove(beside)) next.add(beside);
            }
        }
        // Lights in the middle of high rooms are meant to
        missing.removeIf(pos -> pos.y() < 0 || TOWN.blocks().get(pos).equals("sea_lantern"));
        assertEquals(Set.of(), missing);
    }

    /** Somebody who walks through the town has room for a hat, except below the roofs of the stalls and the crowns of the trees. */
    @Test
    void nothingHangsLowOverTheWays() {
        for (TownLayout.Way way : TOWN.layout().ways()) {
            boolean isStreet = way.movement() == Movement.WALK
                    && List.of(way.from(), way.to()).stream()
                            .noneMatch(
                                    id -> TOWN.layout().spot(id).orElseThrow().kind() == Kind.STALL);
            if (!isStreet) continue;
            BlockPos from = spot(way.from());
            BlockPos to = spot(way.to());
            int steps = 2 * Math.max(Math.abs(to.x() - from.x()), Math.abs(to.z() - from.z()));
            for (int i = 0; i <= steps; i++) {
                int x = (int) Math.floor(from.x() + 0.5 + (to.x() - from.x()) * (double) i / steps);
                int z = (int) Math.floor(from.z() + 0.5 + (to.z() - from.z()) * (double) i / steps);
                int feet = 4;
                // Down to the ground, or to the deck of a bridge
                while (feet > 1
                        && !BRIDGE.matcher(at(new BlockPos(x, feet - 1, z))).matches()) feet--;
                String above = at(new BlockPos(x, feet + 2, z));
                assertTrue(
                        above.equals("air") || above.contains("_leaves"), way + " below " + above + " " + x + " " + z);
            }
        }
    }
}
