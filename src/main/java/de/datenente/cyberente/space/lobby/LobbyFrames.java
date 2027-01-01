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
import de.datenente.cyberente.space.moon.station.MoonStation;
import de.datenente.cyberente.space.moon.station.StationCanvas;
import de.datenente.cyberente.space.moon.station.StationChunks;
import de.datenente.cyberente.space.moon.station.StationSite.ChunkPos;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.WorldLoadEvent;
import org.bukkit.persistence.PersistentDataType;

/** Lobbies used to have an empty portal frame on every dock. Takes them away once per world, and nothing else. */
public final class LobbyFrames implements Listener {

    private static final NamespacedKey REMOVED = SpaceKeys.of("lobby_frames_removed");

    /** The frames as they were built: this far behind the middle of the dock. */
    private static final int OFFSET = 4;

    private static final int HALF_WIDTH = 2;
    private static final int HEIGHT = 5;
    private static final String POST = "quartz_pillar[axis=y]";

    private static final long START_DELAY_TICKS = 100L;
    private static final int CHUNK_MASK = 15;

    private final Logger logger;
    private final TaskScheduler scheduler;
    private final BooleanSupplier enabled;
    private final StationChunks chunks;

    public LobbyFrames(Logger logger, TaskScheduler scheduler, BooleanSupplier enabled) {
        this.logger = logger;
        this.scheduler = scheduler;
        this.enabled = enabled;
        this.chunks = new StationChunks(scheduler);
    }

    /** All blocks of the old frames, relative to the center of the lobby like its blueprint. */
    static Map<BlockPos, String> blocks() {
        Map<BlockPos, String> blocks = new LinkedHashMap<>();
        int distance = LobbyBlueprint.DOCK_DISTANCE + OFFSET;
        for (LobbyBlueprint.Dock dock : LobbyBlueprint.DOCKS) {
            for (int side = -HALF_WIDTH; side <= HALF_WIDTH; side++) {
                blocks.put(dock.at(distance, side, HEIGHT), side == 0 ? StationCanvas.LAMP : StationCanvas.WALL);
            }
            for (int y = 1; y < HEIGHT; y++) {
                blocks.put(dock.at(distance, -HALF_WIDTH, y), POST);
                blocks.put(dock.at(distance, HALF_WIDTH, y), POST);
            }
        }
        return blocks;
    }

    @EventHandler
    public void onWorldLoad(WorldLoadEvent event) {
        this.scheduler.runGlobalLater(() -> start(event.getWorld()), START_DELAY_TICKS);
    }

    /** For lobbies that are loaded already. */
    public void removeLeft() {
        this.scheduler.runGlobal(() -> Bukkit.getWorlds().forEach(this::start));
    }

    /** On the global region. */
    private void start(World world) {
        if (!this.enabled.getAsBoolean() || !LobbyGenerator.isLobby(world)) return;
        if (world.getPersistentDataContainer().has(REMOVED)) return;
        Map<ChunkPos, Map<BlockPos, BlockData>> frames = MoonStation.parse(blocks()).entrySet().stream()
                .collect(Collectors.groupingBy(
                        block -> ChunkPos.of(block.getKey()),
                        Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue)));
        this.chunks
                .visit(world, frames.keySet(), chunk -> remove(chunk, frames))
                .whenComplete((ignored, error) -> {
                    if (error == null) {
                        this.scheduler.runGlobal(() ->
                                world.getPersistentDataContainer().set(REMOVED, PersistentDataType.BOOLEAN, true));
                        return;
                    }
                    this.logger.log(
                            Level.WARNING,
                            "The old frames in the space station " + world.getName()
                                    + " are still there, next try on the next start",
                            error);
                });
    }

    /** Only blocks that are still what they were. On the thread of the chunk. */
    private static void remove(Chunk chunk, Map<ChunkPos, Map<BlockPos, BlockData>> frames) {
        frames.get(new ChunkPos(chunk.getX(), chunk.getZ())).forEach((pos, frame) -> {
            Block block = chunk.getBlock(pos.x() & CHUNK_MASK, LobbyGenerator.FLOOR_Y + pos.y(), pos.z() & CHUNK_MASK);
            if (block.getBlockData().equals(frame)) block.setType(Material.AIR, false);
        });
    }
}
