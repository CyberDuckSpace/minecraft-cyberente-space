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
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.moon.station.StationCanvas;
import de.datenente.cyberente.space.moon.terrain.MoonGenerator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.data.BlockData;
import org.bukkit.generator.ChunkGenerator.ChunkData;
import org.bukkit.generator.WorldInfo;
import org.junit.jupiter.api.Test;

class LobbyGeneratorTest {

    /** Block data strings of the blueprint by their parsed block. */
    final Map<BlockData, String> names = new HashMap<>();

    final LobbyGenerator generator = new LobbyGenerator(block -> {
        BlockData data = mock(BlockData.class);
        this.names.put(data, block);
        return data;
    });

    /** What the generator puts into a chunk, by position in the world. */
    Map<BlockPos, String> generate(int chunkX, int chunkZ) {
        Map<BlockPos, String> placed = new HashMap<>();
        ChunkData chunk = mock(ChunkData.class);
        doAnswer(call -> {
                    int x = call.getArgument(0);
                    int z = call.getArgument(2);
                    assertTrue(x >= 0 && x < 16 && z >= 0 && z < 16, x + "/" + z);
                    BlockPos pos = new BlockPos(chunkX * 16 + x, call.getArgument(1), chunkZ * 16 + z);
                    placed.put(pos, this.names.get(call.<BlockData>getArgument(3)));
                    return null;
                })
                .when(chunk)
                .setBlock(anyInt(), anyInt(), anyInt(), any(BlockData.class));
        this.generator.generateSurface(mock(WorldInfo.class), new Random(0), chunkX, chunkZ, chunk);
        return placed;
    }

    @Test
    void theChunksTogetherAreTheBlueprintAtTheHeightOfTheFloor() {
        Map<BlockPos, String> world = new HashMap<>();
        int chunks = LobbyBlueprint.RADIUS / 16 + 1;
        for (int chunkX = -chunks; chunkX <= chunks; chunkX++) {
            for (int chunkZ = -chunks; chunkZ <= chunks; chunkZ++) world.putAll(generate(chunkX, chunkZ));
        }
        Map<BlockPos, String> expected = new HashMap<>();
        LobbyBlueprint.create()
                .forEach((pos, block) ->
                        expected.put(new BlockPos(pos.x(), LobbyGenerator.FLOOR_Y + pos.y(), pos.z()), block));
        assertEquals(expected, world);
    }

    @Test
    void negativeChunksGetTheirOwnBlocks() {
        assertEquals(StationCanvas.LAMP, generate(0, 0).get(new BlockPos(0, LobbyGenerator.FLOOR_Y, 0)));
        assertFalse(generate(-1, -1).isEmpty());
        assertTrue(generate(-1, -1).keySet().stream().allMatch(pos -> pos.x() < 0 && pos.z() < 0));
    }

    @Test
    void farAwayIsNothing() {
        ChunkData chunk = mock(ChunkData.class);
        this.generator.generateSurface(mock(WorldInfo.class), new Random(0), 40, -40, chunk);
        verifyNoInteractions(chunk);
    }

    @Test
    void theSpawnIsTheMiddleOfTheHub() {
        World world = mock(World.class);
        Location spawn = this.generator.getFixedSpawnLocation(world, new Random(0));
        assertEquals(new Location(world, 0.5, LobbyGenerator.FLOOR_Y + 1, 0.5), spawn);
        assertTrue(generate(0, 0).containsKey(new BlockPos(0, spawn.getBlockY() - 1, 0)));
        assertFalse(generate(0, 0).containsKey(new BlockPos(0, spawn.getBlockY(), 0)));
    }

    @Test
    void onlyWorldsOfThisGeneratorAreLobbies() {
        World world = mock(World.class);
        assertFalse(LobbyGenerator.isLobby(world));
        when(world.getGenerator()).thenReturn(new MoonGenerator());
        assertFalse(LobbyGenerator.isLobby(world));
        when(world.getGenerator()).thenReturn(this.generator);
        assertTrue(LobbyGenerator.isLobby(world));
    }

    /** In the order in which ships take them. */
    @Test
    void theOuterDocksComeLastAndOnlyOnceTheyAreThere() {
        World small = lobby(1);
        World large = lobby(2);
        LobbyGenerator generator = new LobbyGenerator(block -> null);
        when(small.getGenerator()).thenReturn(generator);
        when(large.getGenerator()).thenReturn(generator);
        LobbyGenerator.openOuterDocks(large);
        assertEquals(List.of(38L, 38L, 38L, 38L), distances(small));
        assertEquals(List.of(38L, 38L, 38L, 38L, 69L, 69L, 69L, 69L), distances(large));
    }

    private static World lobby(long id) {
        World world = mock(World.class);
        when(world.getUID()).thenReturn(new UUID(0, id));
        return world;
    }

    private static List<Long> distances(World lobby) {
        return LobbyGenerator.docks(lobby).stream()
                .map(dock -> Math.round(Math.hypot(dock.getX() - 0.5, dock.getZ() - 0.5)))
                .toList();
    }
}
