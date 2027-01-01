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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.datenente.cyberente.space.lobby.LobbyExpansion.Part;
import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.moon.station.StationCanvas;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** All parts of the larger station, alone and together. */
class LobbyExpansionTest {

    private static final Map<BlockPos, String> BAY = BayBlueprint.create();

    /** With everything there is. */
    private static final Map<BlockPos, String> ALL = lobby(EnumSet.allOf(Part.class));

    /** Feet, head and the marker above them. */
    private static final int FIGURE_HEIGHT = 4;

    private static final List<BlockPos> CLERKS =
            List.of(TradeHallBlueprint.BANK, TradeHallBlueprint.AUCTION, BasesHallBlueprint.DESK);

    /** With the bay and both corners of the games. */
    private static Map<BlockPos, String> lobby(Set<Part> parts) {
        Set<NamespacedKey> keys = new HashSet<>(Set.of(GamesCorner.RACES, GamesCorner.TERRACE));
        parts.forEach(part -> keys.add(part.key()));
        return LobbyPart.changed(LobbyExpansion.lobby(keys::contains), BAY);
    }

    /** Where a player gets on foot from the spawn; fails where he would fall off. */
    private static Set<BlockPos> walk(Map<BlockPos, String> lobby, String title) {
        Set<BlockPos> reached = new HashSet<>(Set.of(LobbyBlueprint.SPAWN));
        Deque<BlockPos> open = new ArrayDeque<>(reached);
        while (!open.isEmpty()) {
            for (BlockPos next : BayBlueprintTest.beside(open.remove())) {
                if (isSolid(lobby, next) || isSolid(lobby, next.up(1)) || !reached.add(next)) continue;
                assertTrue(lobby.containsKey(next.up(-1)), title + ": a way over the edge at " + next);
                open.add(next);
            }
        }
        return reached;
    }

    /** Nobody bumps into a sign. */
    private static boolean isSolid(Map<BlockPos, String> lobby, BlockPos pos) {
        String block = lobby.get(pos);
        return block != null && !block.contains("sign");
    }

    private static boolean isNear(Set<BlockPos> reached, BlockPos place, double distance) {
        return reached.stream().anyMatch(pos -> Math.hypot(pos.x() - place.x(), pos.z() - place.z()) <= distance);
    }

    @Test
    void everythingIsReachedOnFoot() {
        Set<BlockPos> reached = walk(ALL, "all");
        List<BlockPos> goals = new ArrayList<>(List.of(
                TradeHallBlueprint.BANK,
                TradeHallBlueprint.AUCTION,
                TrainingHallBlueprint.middle(),
                new BlockPos(RoundsBlueprint.SIGN.x(), 1, RoundsBlueprint.SIGN.z()),
                // The outer ring beside the halls and the way from the races, and a place to look at the stars
                new BlockPos(44, 1, 44),
                new BlockPos(-44, 1, 44),
                new BlockPos(-44, 1, -44),
                new BlockPos(44, 1, -44),
                new BlockPos(61, 1, 25),
                new BlockPos(-25, 1, 61)));
        goals.addAll(OuterRingBlueprint.docks());
        for (BlockPos goal : goals) assertTrue(reached.contains(goal), "no way to " + goal);
        // Who works there is behind the counter
        assertTrue(isNear(reached, BasesHallBlueprint.DESK, 2), "nobody gets to the desk");
    }

    /** Whatever players have built, all others stand alone: with rails, and no part needs a second one but the way to the races. */
    @Test
    void nobodyFallsOffWhateverIsMissing() {
        Part[] all = Part.values();
        for (int bits = 0; bits < 1 << all.length; bits++) {
            Set<Part> parts = EnumSet.noneOf(Part.class);
            for (Part part : all) if ((bits & 1 << part.ordinal()) != 0) parts.add(part);
            if (parts.contains(Part.RACE_WAY) && !parts.contains(Part.OUTER_RING)) continue;
            walk(lobby(parts), parts.toString());
        }
    }

    /** A part can come years later, once the blocks of a player are gone. */
    @Test
    void theOrderDoesNotMatter() {
        List<Part> order = new ArrayList<>(List.of(Part.values()));
        Random random = new Random(7);
        for (int turn = 0; turn < 20; turn++) {
            Collections.shuffle(order, random);
            Map<BlockPos, String> lobby = lobby(Set.of());
            for (Part part : order)
                lobby = LobbyPart.changed(lobby, part.blueprint().onto(lobby));
            assertEquals(ALL, lobby, order.toString());
        }
    }

    /** So the check for changes by players says what it should. */
    @ParameterizedTest
    @EnumSource(Part.class)
    void nothingIsReplacedButRails(Part part) {
        Set<Part> others = EnumSet.complementOf(EnumSet.of(part));
        Map<BlockPos, String> before = lobby(others);
        part.blueprint().onto(before).forEach((pos, block) -> {
            if (!before.containsKey(pos)) return;
            assertEquals(LobbyBlueprint.RAIL, before.get(pos), pos.toString());
            assertEquals(StationCanvas.AIR, block, pos.toString());
        });
    }

    /** Also no air where another part is: it would take away blocks if it came later. */
    @Test
    void noTwoPartsShareAPlace() {
        Set<BlockPos> taken = new HashSet<>(lobby(Set.of()).keySet());
        taken.addAll(BAY.keySet());
        for (Part part : Part.values()) {
            LobbyPart blueprint = part.blueprint();
            Set<BlockPos> own = new HashSet<>(blueprint.floor().keySet());
            own.addAll(blueprint.rest().keySet());
            for (BlockPos pos : own) assertTrue(taken.add(pos), part + " at " + pos);
        }
    }

    @Test
    void theSkyAboveAllDocksIsFree() {
        List<BlockPos> docks = new ArrayList<>(OuterRingBlueprint.docks());
        LobbyBlueprint.DOCKS.forEach(dock -> docks.add(dock.center().up(1)));
        assertEquals(8, Set.copyOf(docks).size());
        for (BlockPos dock : docks) {
            assertEquals(StationCanvas.LAMP, ALL.get(dock.up(-1)));
            for (BlockPos pos : ALL.keySet()) {
                double away = Math.hypot(pos.x() - dock.x(), pos.z() - dock.z());
                if (away > LobbyBlueprint.DOCK_RADIUS + 1 || pos.y() < 1) continue;
                assertEquals(LobbyBlueprint.RAIL, ALL.get(pos), "in the way at " + pos);
                assertTrue(pos.y() == 1 && away > LobbyBlueprint.DOCK_RADIUS - 2, "a rail on the dock at " + pos);
            }
        }
    }

    @Test
    void everyFigureHasRoomForItsMarker() {
        for (BlockPos clerk : CLERKS) {
            assertTrue(ALL.containsKey(clerk.up(-1)), "no floor below " + clerk);
            for (int y = 0; y < FIGURE_HEIGHT; y++) {
                assertFalse(ALL.containsKey(clerk.up(y)), "something above " + clerk);
            }
        }
    }

    @Test
    void everySignHangsOnSomethingAndCanBeRead() {
        int signs = 0;
        for (Part part : Part.values()) {
            LobbyPart blueprint = part.blueprint();
            for (Map.Entry<BlockPos, List<String>> sign : blueprint.signs().entrySet()) {
                BlockPos pos = sign.getKey();
                String block = blueprint.rest().get(pos);
                assertNotNull(block, part + ": no sign at " + pos);
                BlockPos front = switch (block.substring(block.indexOf('=') + 1, block.length() - 1)) {
                    case "north" -> new BlockPos(0, 0, -1);
                    case "south" -> new BlockPos(0, 0, 1);
                    case "west" -> new BlockPos(-1, 0, 0);
                    default -> new BlockPos(1, 0, 0);
                };
                assertTrue(
                        ALL.containsKey(new BlockPos(pos.x() - front.x(), pos.y(), pos.z() - front.z())),
                        part + ": nothing behind the sign at " + pos);
                assertFalse(ALL.containsKey(pos.plus(front)), part + ": something in front of the sign at " + pos);
                assertTrue(sign.getValue().size() <= 3);
                signs++;
            }
        }
        long all = ALL.values().stream().filter(block -> block.contains("sign")).count();
        long before = lobby(Set.of()).values().stream()
                .filter(block -> block.contains("sign"))
                .count();
        assertEquals(all - before, signs, "a sign without a text");
    }

    /** Bedrock has other heights for some blocks: only whole ones, seats aside. */
    @Test
    void onlyKnownBlocksAndNoneToStumbleOver() {
        for (Part part : Part.values()) {
            LobbyPart blueprint = part.blueprint();
            for (String block : blueprint.floor().values()) {
                assertFalse(block.contains("stairs") || block.contains("rod"), part + ": in the floor: " + block);
            }
            List<String> blocks = new ArrayList<>(blueprint.floor().values());
            blocks.addAll(blueprint.rest().values());
            for (String block : blocks) {
                assertNotNull(type(block), part + ": unknown block " + block);
                assertFalse(block.contains("slab") || block.contains("carpet"), part + ": " + block);
            }
        }
    }

    private static Material type(String block) {
        int states = block.indexOf('[');
        return Material.getMaterial((states < 0 ? block : block.substring(0, states)).toUpperCase(Locale.ROOT));
    }

    /** The light on both sides of the outer ring is part of its rail, and nobody has to walk around it. */
    @Test
    void theLightsOfTheOuterRingStandAtItsEdge() {
        Map<BlockPos, String> floor = Part.OUTER_RING.blueprint().floor();
        long posts = Part.OUTER_RING.blueprint().rest().entrySet().stream()
                .filter(block -> block.getKey().y() == 1 && block.getValue().equals(Hall.PILLAR))
                .peek(post -> assertTrue(
                        BayBlueprintTest.beside(post.getKey().up(-1)).stream().anyMatch(pos -> !floor.containsKey(pos)),
                        post.getKey().toString()))
                .count();
        assertEquals(32, posts);
    }

    @Test
    void everythingAndAShipAboveEachDockIsInsideTheBorder() {
        for (BlockPos pos : ALL.keySet()) {
            assertTrue(Math.hypot(pos.x(), pos.z()) <= OuterRingBlueprint.RADIUS, pos.toString());
            assertTrue(LobbyBounds.contains(inWorld(pos)), pos.toString());
        }
        for (BlockPos dock : OuterRingBlueprint.docks()) {
            assertTrue(LobbyBounds.contains(inWorld(dock.up(40))), dock.toString());
        }
    }

    private static Location inWorld(BlockPos pos) {
        return new Location(null, pos.x(), LobbyGenerator.FLOOR_Y + pos.y(), pos.z());
    }
}
