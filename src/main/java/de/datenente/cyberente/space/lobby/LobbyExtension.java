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
import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.moon.station.MoonStation;
import de.datenente.cyberente.space.moon.station.StationChunks;
import de.datenente.cyberente.space.moon.station.StationChunks.Placement;
import de.datenente.cyberente.space.moon.station.StationSite.ChunkPos;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.ChunkSnapshot;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.data.BlockData;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.WorldLoadEvent;
import org.bukkit.persistence.PersistentDataType;

/**
 * Builds something onto the lobby that its generator does not know, once per lobby world, in new ones and in those from
 * before, and only where nobody has changed the lobby.
 */
final class LobbyExtension implements Listener {

    private static final long START_DELAY_TICKS = 100L;
    private static final int CHUNK_MASK = 15;

    /**
     * What is built.
     *
     * @param name for the log
     * @param key on the world: whether it is finished; there is none as long as this is missing
     * @param blocks relative to the center of the lobby like {@link LobbyBlueprint}
     * @param before what has to be there, otherwise somebody has changed it
     */
    record Plan(String name, NamespacedKey key, Map<BlockPos, String> blocks, Map<BlockPos, String> before) {

        /** Onto a lobby as its generator makes it. */
        Plan(String name, NamespacedKey key, Map<BlockPos, String> blocks) {
            this(name, key, blocks, LobbyBlueprint.create());
        }
    }

    /** Learns that it is there, or that there will be none because players have built there. */
    @FunctionalInterface
    interface Settled {
        void accept(World lobby, boolean isThere);
    }

    private final Logger logger;
    private final TaskScheduler scheduler;
    private final BooleanSupplier enabled;
    private final Plan plan;
    private final Consumer<Chunk> finish;
    private final Settled settled;
    private final StationChunks chunks;

    /** Worlds where it is being built. */
    private final Set<UUID> working = ConcurrentHashMap.newKeySet();

    /** Worlds where it is finished. */
    private final Set<UUID> finished = ConcurrentHashMap.newKeySet();

    /** @param finish runs for every chunk after its blocks */
    LobbyExtension(Logger logger, TaskScheduler scheduler, BooleanSupplier enabled, Plan plan, Consumer<Chunk> finish) {
        this(logger, scheduler, enabled, plan, finish, (lobby, isThere) -> {});
    }

    /**
     * @param finish runs for every chunk after its blocks
     * @param settled also told for a lobby that has it already, on the global region or a thread of its own
     */
    LobbyExtension(
            Logger logger,
            TaskScheduler scheduler,
            BooleanSupplier enabled,
            Plan plan,
            Consumer<Chunk> finish,
            Settled settled) {
        this.logger = logger;
        this.scheduler = scheduler;
        this.enabled = enabled;
        this.plan = plan;
        this.finish = finish;
        this.settled = settled;
        this.chunks = new StationChunks(scheduler);
    }

    boolean isFinished(World lobby) {
        return this.finished.contains(lobby.getUID());
    }

    @EventHandler
    public void onWorldLoad(WorldLoadEvent event) {
        this.scheduler.runGlobalLater(() -> start(event.getWorld()), START_DELAY_TICKS);
    }

    /** For lobbies that are loaded already. */
    void buildMissing() {
        this.scheduler.runGlobal(() -> Bukkit.getWorlds().forEach(this::start));
    }

    /** If it is missing in this world. On the global region. */
    void start(World world) {
        if (!this.enabled.getAsBoolean() || !LobbyGenerator.isLobby(world)) return;
        Boolean built = world.getPersistentDataContainer().get(this.plan.key(), PersistentDataType.BOOLEAN);
        if (Boolean.TRUE.equals(built)) {
            this.finished.add(world.getUID());
            this.settled.accept(world, true);
            return;
        }
        if (!this.working.add(world.getUID())) return;
        Map<ChunkPos, List<Placement>> placements = placements(MoonStation.parse(this.plan.blocks()));
        this.chunks.snapshots(world, List.copyOf(placements.keySet())).whenComplete((snapshots, error) -> {
            if (error != null) {
                failed(world, error);
                return;
            }
            // After a restart the blocks there are the unfinished part
            if (built == null && !isFree(snapshots)) {
                this.working.remove(world.getUID());
                this.logger.info("No " + this.plan.name() + " in the space station " + world.getName()
                        + ": something was built there");
                this.settled.accept(world, false);
                return;
            }
            this.scheduler.runGlobal(() -> build(world, placements));
        });
    }

    static BlockPos inWorld(BlockPos pos) {
        return new BlockPos(pos.x(), LobbyGenerator.FLOOR_Y + pos.y(), pos.z());
    }

    private static Map<ChunkPos, List<Placement>> placements(Map<BlockPos, BlockData> blocks) {
        return blocks.entrySet().stream()
                .map(block -> new Placement(inWorld(block.getKey()), block.getValue()))
                .collect(Collectors.groupingBy(placement -> ChunkPos.of(placement.pos())));
    }

    /** Whether nobody has changed the place. */
    private boolean isFree(Map<ChunkPos, ChunkSnapshot> snapshots) {
        Map<BlockPos, BlockData> lobby = MoonStation.parse(this.plan.before());
        return this.plan.blocks().keySet().stream().allMatch(relative -> {
            BlockPos pos = inWorld(relative);
            Material type =
                    snapshots.get(ChunkPos.of(pos)).getBlockType(pos.x() & CHUNK_MASK, pos.y(), pos.z() & CHUNK_MASK);
            BlockData generated = lobby.get(relative);
            return generated == null ? type.isAir() : type == generated.getMaterial();
        });
    }

    /** On the global region. */
    private void build(World world, Map<ChunkPos, List<Placement>> placements) {
        mark(world, false);
        this.chunks.place(world, placements, this.finish).whenComplete((ignored, error) -> {
            if (error != null) {
                failed(world, error);
                return;
            }
            this.scheduler.runGlobal(() -> {
                mark(world, true);
                this.finished.add(world.getUID());
                this.working.remove(world.getUID());
                this.logger.info(
                        "The " + this.plan.name() + " in the space station " + world.getName() + " is finished");
                this.settled.accept(world, true);
            });
        });
    }

    private void mark(World world, boolean isFinished) {
        world.getPersistentDataContainer().set(this.plan.key(), PersistentDataType.BOOLEAN, isFinished);
    }

    private void failed(World world, Throwable error) {
        this.working.remove(world.getUID());
        this.logger.log(
                Level.WARNING,
                "The " + this.plan.name() + " in the space station " + world.getName()
                        + " could not be built, next try on the next start",
                error);
    }
}
