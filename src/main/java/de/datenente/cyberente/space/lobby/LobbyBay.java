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

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.places.SafePlace;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.moon.station.MoonStation;
import de.datenente.cyberente.space.moon.station.StationChunks;
import de.datenente.cyberente.space.moon.station.StationChunks.Placement;
import de.datenente.cyberente.space.moon.station.StationSite.ChunkPos;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.ChunkSnapshot;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Sign;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.sign.Side;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.WorldLoadEvent;
import org.bukkit.persistence.PersistentDataType;

/**
 * Builds the {@link BayBlueprint} once per lobby world, in new ones and in those from before, and only where nobody has
 * changed the lobby. Players who died arrive there.
 */
public final class LobbyBay implements Listener {

    /** Whether the room of a world is finished; there is none as long as this is missing. */
    private static final NamespacedKey FINISHED = SpaceKeys.of("lobby_bay");

    private static final long START_DELAY_TICKS = 100L;
    private static final int CHUNK_MASK = 15;

    private final Logger logger;
    private final TaskScheduler scheduler;
    private final Messages messages;
    private final BooleanSupplier enabled;
    private final StationChunks chunks;

    /** Worlds whose room is being built. */
    private final Set<UUID> working = ConcurrentHashMap.newKeySet();

    /** Worlds with a finished room. */
    private final Set<UUID> finished = ConcurrentHashMap.newKeySet();

    /** Players who die together arrive in front of different capsules. */
    private final AtomicInteger next = new AtomicInteger();

    public LobbyBay(Logger logger, TaskScheduler scheduler, Messages messages, BooleanSupplier enabled) {
        this.logger = logger;
        this.scheduler = scheduler;
        this.messages = messages;
        this.enabled = enabled;
        this.chunks = new StationChunks(scheduler);
    }

    /** A free place in front of a capsule, empty without a finished room. On the thread of the region. */
    public Optional<Location> arrival(World lobby) {
        if (!this.finished.contains(lobby.getUID())) return Optional.empty();
        List<BlockPos> places = BayBlueprint.ARRIVALS;
        int first = this.next.getAndIncrement();
        return IntStream.range(0, places.size())
                .mapToObj(index -> places.get(Math.floorMod(first + index, places.size())))
                .map(place -> LobbyGenerator.standing(lobby, place))
                .filter(SafePlace::isSafe)
                .findFirst();
    }

    // region Build
    @EventHandler
    public void onWorldLoad(WorldLoadEvent event) {
        this.scheduler.runGlobalLater(() -> start(event.getWorld()), START_DELAY_TICKS);
    }

    /** For lobbies that are loaded already. */
    public void buildMissing() {
        this.scheduler.runGlobal(() -> Bukkit.getWorlds().forEach(this::start));
    }

    /** On the global region. */
    private void start(World world) {
        if (!this.enabled.getAsBoolean() || !LobbyGenerator.isLobby(world)) return;
        Boolean built = world.getPersistentDataContainer().get(FINISHED, PersistentDataType.BOOLEAN);
        if (Boolean.TRUE.equals(built)) {
            this.finished.add(world.getUID());
            return;
        }
        if (!this.working.add(world.getUID())) return;
        Map<ChunkPos, List<Placement>> placements = placements(MoonStation.parse(BayBlueprint.create()));
        this.chunks.snapshots(world, List.copyOf(placements.keySet())).whenComplete((snapshots, error) -> {
            if (error != null) {
                failed(world, error);
                return;
            }
            // After a restart the blocks there are the unfinished room
            if (built == null && !isFree(snapshots)) {
                this.working.remove(world.getUID());
                this.logger.info("No medical bay in the lobby " + world.getName()
                        + ": something was built there. Who died appears at the spawn");
                return;
            }
            this.scheduler.runGlobal(() -> build(world, placements));
        });
    }

    private static BlockPos inWorld(BlockPos pos) {
        return new BlockPos(pos.x(), LobbyGenerator.FLOOR_Y + pos.y(), pos.z());
    }

    private static Map<ChunkPos, List<Placement>> placements(Map<BlockPos, BlockData> blocks) {
        return blocks.entrySet().stream()
                .map(block -> new Placement(inWorld(block.getKey()), block.getValue()))
                .collect(Collectors.groupingBy(placement -> ChunkPos.of(placement.pos())));
    }

    /** Whether the place looks as it was generated. */
    private static boolean isFree(Map<ChunkPos, ChunkSnapshot> snapshots) {
        Map<BlockPos, BlockData> lobby = MoonStation.parse(LobbyBlueprint.create());
        return BayBlueprint.create().keySet().stream().allMatch(relative -> {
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
        this.chunks.place(world, placements, this::label).whenComplete((ignored, error) -> {
            if (error != null) {
                failed(world, error);
                return;
            }
            this.scheduler.runGlobal(() -> {
                mark(world, true);
                this.finished.add(world.getUID());
                this.working.remove(world.getUID());
                this.logger.info("The medical bay in the lobby " + world.getName() + " is finished");
            });
        });
    }

    private static void mark(World world, boolean finished) {
        world.getPersistentDataContainer().set(FINISHED, PersistentDataType.BOOLEAN, finished);
    }

    private void failed(World world, Throwable error) {
        this.working.remove(world.getUID());
        this.logger.log(
                Level.WARNING,
                "The medical bay in the lobby " + world.getName() + " could not be built, next try on the next start",
                error);
    }
    // endregion

    // region Signs
    private void label(Chunk chunk) {
        write(chunk, BayBlueprint.NAME_SIGN, List.of(this.messages.text("lobby.bay.title")));
        write(
                chunk,
                BayBlueprint.EXIT_SIGN,
                List.of(this.messages.text("lobby.bay.exit"), this.messages.text("lobby.bay.exit-spawn")));
    }

    /** Below an empty line, if the sign is in this chunk. */
    private static void write(Chunk chunk, BlockPos relative, List<Component> lines) {
        BlockPos pos = inWorld(relative);
        if (!ChunkPos.of(pos).equals(new ChunkPos(chunk.getX(), chunk.getZ()))) return;
        if (!(chunk.getBlock(pos.x() & CHUNK_MASK, pos.y(), pos.z() & CHUNK_MASK)
                        .getState()
                instanceof Sign sign)) return;
        List<Component> text = new ArrayList<>(List.of(Component.empty()));
        text.addAll(lines);
        for (int line = 0; line < text.size(); line++) sign.getSide(Side.FRONT).line(line, text.get(line));
        sign.setWaxed(true);
        sign.update();
    }
    // endregion
}
