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

import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.moon.station.StationCanvas;
import de.datenente.cyberente.space.moon.station.StationSite.ChunkPos;
import de.datenente.cyberente.space.trash.TrashCan;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.logging.Logger;
import org.bukkit.Chunk;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.event.Listener;

/** The trash can of the lobby worlds, at a wall near those who buy and sell. */
final class LobbyTrash {

    private static final int CHUNK_MASK = 15;

    private static final List<BlockPos> SIDES =
            List.of(new BlockPos(1, 0, 0), new BlockPos(-1, 0, 0), new BlockPos(0, 0, 1), new BlockPos(0, 0, -1));

    private final BlockPos place = place();
    private final LobbyExtension can;

    LobbyTrash(Logger logger, TaskScheduler scheduler, BooleanSupplier enabled) {
        Map<BlockPos, String> blocks =
                Map.of(this.place, TrashCan.MATERIAL.getKey().getKey(), this.place.up(1), StationCanvas.AIR);
        this.can = new LobbyExtension(
                logger,
                scheduler,
                enabled,
                new LobbyExtension.Plan("trash can", SpaceKeys.of("lobby_trash_can"), blocks),
                this::mark);
    }

    /** Relative to the middle of the lobby: at a wall of the hub, on no way and not in front of somebody. */
    static BlockPos place() {
        Map<BlockPos, String> lobby = LobbyBlueprint.create();
        List<BlockPos> people = new ArrayList<>(LobbyBlueprint.FLAG_SHOP);
        people.addAll(List.of(LobbyBlueprint.SHOP, LobbyBlueprint.BUYER, LobbyBlueprint.LEADER, LobbyPad.floor()));
        return lobby.keySet().stream()
                .filter(floor -> floor.y() == 0 && !isAir(lobby, floor))
                .map(floor -> floor.up(1))
                .filter(feet -> isAir(lobby, feet) && isAir(lobby, feet.up(1)))
                .filter(feet -> SIDES.stream().anyMatch(side -> !isAir(lobby, feet.plus(side))))
                .filter(feet -> Math.min(Math.abs(feet.x()), Math.abs(feet.z())) > LobbyBlueprint.WALK_HALF_WIDTH + 1)
                .filter(feet -> people.stream().allMatch(other -> distance(feet, other) > 2 * 2))
                .min(Comparator.<BlockPos>comparingInt(feet -> distance(feet, LobbyBlueprint.BUYER))
                        .thenComparingInt(BlockPos::x)
                        .thenComparingInt(BlockPos::z))
                .orElseThrow();
    }

    private static boolean isAir(Map<BlockPos, String> blocks, BlockPos pos) {
        return StationCanvas.AIR.equals(blocks.getOrDefault(pos, StationCanvas.AIR));
    }

    private static int distance(BlockPos one, BlockPos other) {
        int x = one.x() - other.x();
        int z = one.z() - other.z();
        return x * x + z * z;
    }

    Listener listener() {
        return this.can;
    }

    /** For lobbies that are loaded already. */
    void buildMissing() {
        this.can.buildMissing();
    }

    /** Where the one of a lobby is. */
    List<Block> blocks(World world) {
        if (!LobbyGenerator.isLobby(world)) return List.of();
        BlockPos pos = LobbyExtension.inWorld(this.place);
        return List.of(world.getBlockAt(pos.x(), pos.y(), pos.z()));
    }

    private void mark(Chunk chunk) {
        BlockPos pos = LobbyExtension.inWorld(this.place);
        if (!ChunkPos.of(pos).equals(new ChunkPos(chunk.getX(), chunk.getZ()))) return;
        TrashCan.place(chunk.getBlock(pos.x() & CHUNK_MASK, pos.y(), pos.z() & CHUNK_MASK));
    }
}
