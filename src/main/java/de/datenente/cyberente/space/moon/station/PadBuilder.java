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
import de.datenente.cyberente.space.battery.charging.ChargingPad;
import de.datenente.cyberente.space.moon.station.StationSite.ChunkPos;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.IntStream;
import org.bukkit.ChunkSnapshot;
import org.bukkit.Material;
import org.bukkit.World;

/**
 * Makes one block of the floor of a building a {@link ChargingPad}, also long after it was built: only where the floor is still
 * as it was, and nothing else changes. Whoever asks remembers that it is done.
 */
public final class PadBuilder {

    private static final int ROOM = 2;

    private final Logger logger;
    private final TaskScheduler scheduler;
    private final StationChunks chunks;

    public PadBuilder(Logger logger, TaskScheduler scheduler) {
        this.logger = logger;
        this.scheduler = scheduler;
        this.chunks = new StationChunks(scheduler);
    }

    /**
     * A finished building and where its pad can be.
     *
     * @param name for the log, like {@code "the station"}
     * @param middle of its floor, in the world
     * @param blocks its blueprint, relative to the middle
     * @param floors relative to the middle, the best first; see {@link PadPlaces}
     */
    public record Building(String name, BlockPos middle, Map<BlockPos, String> blocks, List<BlockPos> floors) {

        private BlockPos inWorld(BlockPos pos) {
            return pos.plus(this.middle);
        }
    }

    /**
     * On the global region.
     *
     * @param done runs there afterwards, also if players have left no place for a pad; not after an error
     * @return ends on the global region after that, in any case without an error
     */
    public CompletableFuture<Void> build(World world, Building building, Runnable done) {
        List<ChunkPos> around = building.floors().stream()
                .map(building::inWorld)
                .map(ChunkPos::of)
                .distinct()
                .toList();
        CompletableFuture<Void> end = new CompletableFuture<>();
        this.chunks
                .snapshots(world, around)
                .thenCompose(snapshots -> build(world, building, snapshots))
                .whenComplete((ignored, error) -> this.scheduler.runGlobal(() -> {
                    if (error == null) done.run();
                    else warn(world, building, error);
                    end.complete(null);
                }));
        return end;
    }

    private void warn(World world, Building building, Throwable error) {
        this.logger.log(
                Level.WARNING,
                "The charging pad in " + building.name() + " in world " + world.getName()
                        + " could not be built, next try on the next start",
                error);
    }

    private CompletableFuture<Void> build(World world, Building building, Map<ChunkPos, ChunkSnapshot> snapshots) {
        String where = building.name() + " in world " + world.getName();
        BlockPos place = building.floors().stream()
                // The server stopped before it was remembered
                .filter(floor -> type(snapshots, building.inWorld(floor)) == ChargingPad.MATERIAL)
                .findFirst()
                .or(() -> building.floors().stream()
                        .filter(floor -> isAsBuilt(building, floor, snapshots))
                        .findFirst())
                .map(building::inWorld)
                .orElse(null);
        if (place == null) {
            this.logger.warning("No place for a charging pad in " + where
                    + ": players have changed the floor. An admin can put one there with /build and"
                    + " /give @s cyberente:charging_pad");
            return CompletableFuture.completedFuture(null);
        }
        this.logger.info("Adding a charging pad to " + where);
        return this.chunks.visit(
                world,
                List.of(ChunkPos.of(place)),
                chunk -> ChargingPad.place(chunk.getBlock(place.x() & 15, place.y(), place.z() & 15)));
    }

    private static boolean isAsBuilt(Building building, BlockPos floor, Map<ChunkPos, ChunkSnapshot> snapshots) {
        BlockPos pos = building.inWorld(floor);
        String built = building.blocks().get(floor).replaceFirst("\\[.*", "");
        return type(snapshots, pos) == Material.matchMaterial(built)
                && IntStream.rangeClosed(1, ROOM)
                        .allMatch(above -> type(snapshots, pos.up(above)).isAir());
    }

    private static Material type(Map<ChunkPos, ChunkSnapshot> snapshots, BlockPos pos) {
        return snapshots.get(ChunkPos.of(pos)).getBlockType(pos.x() & 15, pos.y(), pos.z() & 15);
    }
}
