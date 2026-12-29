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
package de.datenente.cyberente.space.moon.station;

import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.moon.station.StationMarker.Entry;
import de.datenente.cyberente.space.moon.station.StationSite.ChunkPos;
import de.datenente.cyberente.space.suit.bench.BenchBlock;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.ChunkSnapshot;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.BlockFace;

/**
 * Puts a suit bench into the main station of each world, new or finished long ago: once per world and only where nothing
 * stands.
 */
public final class StationBench {

    /** On the free south wall of the lab, relative to the middle and floor of the station. The best place comes first. */
    static final List<BlockPos> MOON = List.of(
            new BlockPos(StationBlueprint.ROOM_DISTANCE, 1, 7),
            new BlockPos(StationBlueprint.ROOM_DISTANCE - 2, 1, 7),
            new BlockPos(StationBlueprint.ROOM_DISTANCE + 2, 1, 7));

    /** In the dome, beside the bookshelves. */
    static final List<BlockPos> MARS = List.of(
            new BlockPos(-3, 1, PadBlueprint.DOME_Z + 6),
            new BlockPos(3, 1, PadBlueprint.DOME_Z + 6),
            new BlockPos(-4, 1, PadBlueprint.DOME_Z + 5));

    private static final BlockFace FRONT = BlockFace.NORTH;

    private final Logger logger;
    private final TaskScheduler scheduler;
    private final StationChunks chunks;
    private final MoonStation station;
    private final LandingPads pads;
    private final BooleanSupplier enabled;
    private final Supplier<List<Component>> text;
    private final StationMarker marker = new StationMarker("station_bench");
    /** Whether the sign has the present name of the bench. */
    private final StationMarker signMarker = new StationMarker("station_bench_sign");

    /** Worlds in which it is being built. */
    private final Set<UUID> working = ConcurrentHashMap.newKeySet();

    /**
     * @param enabled while it is off nothing is built
     * @param text for the sign
     */
    public StationBench(
            Logger logger,
            TaskScheduler scheduler,
            MoonStation station,
            LandingPads pads,
            BooleanSupplier enabled,
            Supplier<List<Component>> text) {
        this.logger = logger;
        this.scheduler = scheduler;
        this.chunks = new StationChunks(scheduler);
        this.station = station;
        this.pads = pads;
        this.enabled = enabled;
        this.text = text;
        station.onReady(this::start);
        pads.onReady(this::start);
    }

    /** It was switched on. On the global region. */
    public void buildMissing() {
        Bukkit.getWorlds().forEach(this::start);
    }

    /** On the global region. */
    private void start(World world) {
        if (!this.enabled.getAsBoolean()) return;
        boolean isBuilt = this.marker.read(world).isPresent();
        if (isBuilt && this.signMarker.read(world).isPresent()) return;
        boolean isMars = LandingPads.isMars(world);
        Entry building = (isMars ? this.pads.entry(world) : this.station.entry(world))
                .filter(Entry::done)
                .orElse(null);
        if (building == null || !this.working.add(world.getUID())) return;
        StationSite site = building.site();
        List<BlockPos> places = (isMars ? MARS : MOON)
                .stream()
                        .map(pos -> new BlockPos(site.x() + pos.x(), building.floor() + pos.y(), site.z() + pos.z()))
                        .toList();
        List<ChunkPos> around = places.stream().map(ChunkPos::of).distinct().toList();
        this.chunks
                .snapshots(world, around)
                .thenCompose(
                        snapshots -> isBuilt ? renameSigns(world, places, around) : build(world, places, snapshots))
                .whenComplete((ignored, error) -> {
                    this.working.remove(world.getUID());
                    if (error == null) {
                        this.scheduler.runGlobal(() -> {
                            this.marker.write(world, building);
                            this.signMarker.write(world, building);
                        });
                    } else {
                        this.logger.log(
                                Level.WARNING,
                                "The suit bench in world " + world.getName()
                                        + " could not be built, next try on the next start",
                                error);
                    }
                });
    }

    private CompletableFuture<Void> build(World world, List<BlockPos> places, Map<ChunkPos, ChunkSnapshot> snapshots) {
        BlockPos place = places.stream()
                .filter(pos -> BenchBlock.fits(type(snapshots, pos, 0), type(snapshots, pos, 1)))
                .findFirst()
                .orElse(null);
        if (place == null) {
            this.logger.warning("No place for the suit bench in the station in world " + world.getName()
                    + ": players have built there. An admin can put one there with /build and"
                    + " /give @s cyberente:suit_bench");
            return CompletableFuture.completedFuture(null);
        }
        this.logger.info("Adding a suit bench to the station in world " + world.getName());
        return this.chunks.visit(
                world,
                List.of(ChunkPos.of(place)),
                chunk -> BenchBlock.place(
                        chunk.getBlock(place.x() & 15, place.y(), place.z() & 15), FRONT, this.text.get()));
    }

    /** Benches from before Space 2.4.0 have their old name on the sign. */
    private CompletableFuture<Void> renameSigns(World world, List<BlockPos> places, List<ChunkPos> around) {
        return this.chunks.visit(
                world,
                around,
                chunk -> places.stream()
                        .filter(pos -> ChunkPos.of(pos).equals(new ChunkPos(chunk.getX(), chunk.getZ())))
                        .map(pos -> chunk.getBlock(pos.x() & 15, pos.y(), pos.z() & 15))
                        .forEach(bench -> BenchBlock.renameSign(bench, this.text.get())));
    }

    private static Material type(Map<ChunkPos, ChunkSnapshot> snapshots, BlockPos pos, int above) {
        return snapshots.get(ChunkPos.of(pos)).getBlockType(pos.x() & 15, pos.y() + above, pos.z() & 15);
    }
}
