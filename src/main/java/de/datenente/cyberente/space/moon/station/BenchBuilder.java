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
import de.datenente.cyberente.space.moon.station.StationSite.ChunkPos;
import de.datenente.cyberente.space.planets.PlanetBase.Spot;
import de.datenente.cyberente.space.suit.bench.BenchBlock;
import de.datenente.cyberente.space.suit.bench.BenchLook;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
import java.util.logging.Logger;
import net.kyori.adventure.text.Component;
import org.bukkit.Chunk;
import org.bukkit.ChunkSnapshot;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;

/**
 * Puts an upgrade bench into a building, also long after it was built: only where nothing stands, and nothing else changes.
 * Whoever asks remembers that it is done.
 */
public final class BenchBuilder {

    private final Logger logger;
    private final StationChunks chunks;
    private final Supplier<List<Component>> text;

    /** @param text for the sign */
    public BenchBuilder(Logger logger, TaskScheduler scheduler, Supplier<List<Component>> text) {
        this.logger = logger;
        this.chunks = new StationChunks(scheduler);
        this.text = text;
    }

    /**
     * A finished building and where its bench can be.
     *
     * @param name for the log, like {@code "the station"}
     * @param places in the world, the best first
     * @param floors what has to lie below a place, as it was built; a place that is missing takes everything
     */
    public record Building(String name, List<Spot> places, Map<Spot, Material> floors) {

        Building(String name, List<Spot> places) {
            this(name, places, Map.of());
        }
    }

    /** The future ends without an error as well if players have left no place. */
    public CompletableFuture<Void> build(World world, Building building, BenchLook look) {
        return this.chunks
                .snapshots(world, chunks(building.places()))
                .thenCompose(snapshots -> build(world, building, look, snapshots));
    }

    private CompletableFuture<Void> build(
            World world, Building building, BenchLook look, Map<ChunkPos, ChunkSnapshot> snapshots) {
        // The server stopped before it was remembered
        if (building.places().stream().anyMatch(place -> isBench(snapshots, place))) {
            return renew(world, building.places(), look);
        }
        String where = building.name() + " in world " + world.getName();
        Spot place = building.places().stream()
                .filter(spot -> isFree(building, spot, snapshots))
                .findFirst()
                .orElse(null);
        if (place == null) {
            this.logger.warning("No place for the suit bench in " + where
                    + ": players have built there. An admin can put one there with /build and"
                    + " /give @s cyberente:suit_bench");
            return CompletableFuture.completedFuture(null);
        }
        this.logger.info("Adding a suit bench to " + where);
        return this.chunks.visit(
                world,
                chunks(List.of(place)),
                chunk -> BenchBlock.place(block(chunk, place), place.look(), look, this.text.get()));
    }

    /** Gives a bench its present look; those from before Space 2.4.0 also have their old name on the sign. */
    public CompletableFuture<Void> renew(World world, List<Spot> places, BenchLook look) {
        return this.chunks.visit(
                world,
                chunks(places),
                chunk -> places.stream()
                        .filter(place -> ChunkPos.of(place.feet()).equals(new ChunkPos(chunk.getX(), chunk.getZ())))
                        .map(place -> block(chunk, place))
                        .forEach(bench -> {
                            BenchBlock.restyle(bench, look);
                            BenchBlock.renameSign(bench, this.text.get());
                        }));
    }

    private static List<ChunkPos> chunks(List<Spot> places) {
        return places.stream()
                .map(place -> ChunkPos.of(place.feet()))
                .distinct()
                .toList();
    }

    private static boolean isFree(Building building, Spot place, Map<ChunkPos, ChunkSnapshot> snapshots) {
        BlockPos feet = place.feet();
        Material floor = building.floors().get(place);
        return BenchBlock.fits(type(snapshots, feet), type(snapshots, feet.up(1)))
                && (floor == null || floor == type(snapshots, feet.up(-1)));
    }

    private static boolean isBench(Map<ChunkPos, ChunkSnapshot> snapshots, Spot place) {
        BlockPos pos = place.feet();
        return BenchBlock.isBench(snapshots.get(ChunkPos.of(pos)).getBlockData(pos.x() & 15, pos.y(), pos.z() & 15));
    }

    private static Block block(Chunk chunk, Spot place) {
        BlockPos pos = place.feet();
        return chunk.getBlock(pos.x() & 15, pos.y(), pos.z() & 15);
    }

    private static Material type(Map<ChunkPos, ChunkSnapshot> snapshots, BlockPos pos) {
        return snapshots.get(ChunkPos.of(pos)).getBlockType(pos.x() & 15, pos.y(), pos.z() & 15);
    }
}
