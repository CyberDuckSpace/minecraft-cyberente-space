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
package de.datenente.cyberente.space.storage;

import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.MarkedBlocks;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;

/**
 * Assigns the chests a station was built with to it, each place once: new ones as soon as they stand, those from before when
 * their chunk is there. Afterwards it is up to the admins. Blocks and contents stay as they are.
 */
final class BuiltChests {

    private static final long CHECK_TICKS = 20;
    private static final int CHUNK_BITS = 4;

    /** The places that had their turn, whatever stands there now. */
    private static final MarkedBlocks DONE = new MarkedBlocks("storage_chests");

    private final TaskScheduler scheduler;
    private final StationBases bases;
    private final StorageChests chests;
    private final Function<World, List<Block>> enderChests;

    /** The same for the loaded worlds, so nobody has to look again. */
    private final Set<Block> known = ConcurrentHashMap.newKeySet();

    /** @param enderChests where else a station from before can have its ender chest, see StationStorage */
    BuiltChests(
            TaskScheduler scheduler,
            StationBases bases,
            StorageChests chests,
            Function<World, List<Block>> enderChests) {
        this.scheduler = scheduler;
        this.bases = bases;
        this.chests = chests;
        this.enderChests = enderChests;
    }

    void start() {
        this.scheduler.runGlobalTimer(task -> check(), CHECK_TICKS, CHECK_TICKS);
    }

    /** On the global region. */
    private void check() {
        Set<Block> places = places(this.bases::chestPlaces);
        // In some stations the first place for it was taken
        Set<Block> others = places(this.enderChests);
        others.removeAll(places);
        this.known.removeIf(place -> !places.contains(place) && !others.contains(place));
        waiting(places).forEach(place -> this.scheduler.runAt(place.getLocation(), () -> assign(place)));
        waiting(others)
                .forEach(place -> this.scheduler.runAt(place.getLocation(), () -> {
                    if (place.getType() == Material.ENDER_CHEST) assign(place);
                }));
    }

    private static Set<Block> places(Function<World, List<Block>> inWorld) {
        return Bukkit.getWorlds().stream()
                .flatMap(world -> inWorld.apply(world).stream())
                .collect(Collectors.toSet());
    }

    private List<Block> waiting(Set<Block> places) {
        return places.stream()
                .filter(place -> !this.known.contains(place) && isLoaded(place))
                .toList();
    }

    /** On the region of the block. */
    private void assign(Block place) {
        if (!DONE.has(place)) {
            // Not built yet, or taken away: it waits for its chest
            if (!StorageChests.isPossible(place)) {
                if (place.getType() == Material.TRAPPED_CHEST) this.known.add(place);
                return;
            }
            if (!this.chests.isAssigned(place)) this.chests.assignHere(place);
            DONE.add(place);
        }
        this.known.add(place);
    }

    private static boolean isLoaded(Block block) {
        return block.getWorld().isChunkLoaded(block.getX() >> CHUNK_BITS, block.getZ() >> CHUNK_BITS);
    }
}
