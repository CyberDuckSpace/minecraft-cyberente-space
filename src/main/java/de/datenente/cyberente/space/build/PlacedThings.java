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
package de.datenente.cyberente.space.build;

import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.moon.station.BlockPos;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.IntStream;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.world.WorldLoadEvent;
import org.bukkit.event.world.WorldUnloadEvent;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

/**
 * What admins have added to bases with the {@link AdminItems}: no blueprint knows it. Saved in the data of the world, each by
 * one block. Whoever breaks that block takes it away.
 */
public final class PlacedThings implements Listener {

    /** Never rename them: what is placed already would be lost. */
    public enum Kind {
        STATION_CHEST,
        /** The middle of its floor. */
        LANDING_PAD,
        AIR_GENERATOR;

        private NamespacedKey key() {
            return SpaceKeys.of("placed_" + name().toLowerCase(Locale.ROOT));
        }
    }

    private static final int NUMBERS = 3;

    private record Place(UUID world, Kind kind) {}

    private final TaskScheduler scheduler;
    private final Map<Place, Set<BlockPos>> places = new ConcurrentHashMap<>();

    public PlacedThings(TaskScheduler scheduler) {
        this.scheduler = scheduler;
    }

    // region Saving
    /** For the worlds that are there already. While the plugin is being enabled. */
    public void start() {
        Bukkit.getWorlds().forEach(this::load);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onWorldLoad(WorldLoadEvent event) {
        load(event.getWorld());
    }

    @EventHandler
    public void onWorldUnload(WorldUnloadEvent event) {
        this.places.keySet().removeIf(place -> place.world().equals(event.getWorld().getUID()));
    }

    private void load(World world) {
        for (Kind kind : Kind.values()) {
            int[] saved = world.getPersistentDataContainer().get(kind.key(), PersistentDataType.INTEGER_ARRAY);
            if (saved != null) in(world.getUID(), kind).addAll(read(saved));
        }
    }

    static List<BlockPos> read(int[] saved) {
        return IntStream.range(0, saved.length / NUMBERS)
                .map(index -> index * NUMBERS)
                .mapToObj(start -> new BlockPos(saved[start], saved[start + 1], saved[start + 2]))
                .toList();
    }

    static int[] write(Set<BlockPos> places) {
        return places.stream()
                .flatMapToInt(place -> IntStream.of(place.x(), place.y(), place.z()))
                .toArray();
    }

    /** The data of a world belongs to the global region. */
    private void save(World world, Kind kind) {
        this.scheduler.runGlobal(() -> {
            PersistentDataContainer data = world.getPersistentDataContainer();
            int[] places = write(in(world.getUID(), kind));
            if (places.length == 0) data.remove(kind.key());
            else data.set(kind.key(), PersistentDataType.INTEGER_ARRAY, places);
        });
    }
    // endregion

    private Set<BlockPos> in(UUID world, Kind kind) {
        return this.places.computeIfAbsent(new Place(world, kind), place -> ConcurrentHashMap.newKeySet());
    }

    private static BlockPos place(Block block) {
        return new BlockPos(block.getX(), block.getY(), block.getZ());
    }

    /** From any thread, like all the others. */
    public void add(Kind kind, Block block) {
        if (in(block.getWorld().getUID(), kind).add(place(block))) save(block.getWorld(), kind);
    }

    public boolean has(Kind kind, Block block) {
        return in(block.getWorld().getUID(), kind).contains(place(block));
    }

    /** What is there now is not asked. */
    public List<Block> in(World world, Kind kind) {
        List<Block> blocks = new ArrayList<>();
        in(world.getUID(), kind).forEach(place -> blocks.add(world.getBlockAt(place.x(), place.y(), place.z())));
        return blocks;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Block block = event.getBlock();
        Arrays.stream(Kind.values())
                .filter(kind -> in(block.getWorld().getUID(), kind).remove(place(block)))
                .forEach(kind -> save(block.getWorld(), kind));
    }
}
