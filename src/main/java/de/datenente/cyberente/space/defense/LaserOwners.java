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
package de.datenente.cyberente.space.defense;

import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.SpaceKeys;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.WorldLoadEvent;
import org.bukkit.event.world.WorldUnloadEvent;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

/** How many lasers each player has on this server, also in chunks that are not loaded. Saved in the worlds. */
final class LaserOwners implements Listener {

    private static final NamespacedKey KEY = SpaceKeys.of("defense_lasers");

    private record Spot(UUID world, int x, int y, int z) {

        static Spot of(Block block) {
            return new Spot(block.getWorld().getUID(), block.getX(), block.getY(), block.getZ());
        }
    }

    private final TaskScheduler scheduler;
    private final Map<Spot, UUID> owners = new ConcurrentHashMap<>();

    LaserOwners(TaskScheduler scheduler) {
        this.scheduler = scheduler;
    }

    /** From any thread. */
    long count(UUID owner) {
        return this.owners.values().stream().filter(owner::equals).count();
    }

    void add(Block block, UUID owner) {
        if (!owner.equals(this.owners.put(Spot.of(block), owner))) save(block.getWorld());
    }

    void remove(Block block) {
        if (this.owners.remove(Spot.of(block)) != null) save(block.getWorld());
    }

    /** Forgets those that something else has taken away. On the region of the chunk. */
    void check(Chunk chunk) {
        UUID world = chunk.getWorld().getUID();
        boolean isChanged = this.owners
                .keySet()
                .removeIf(spot -> spot.world().equals(world)
                        && spot.x() >> 4 == chunk.getX()
                        && spot.z() >> 4 == chunk.getZ()
                        && LaserData.of(chunk.getBlock(spot.x() & 15, spot.y(), spot.z() & 15))
                                .isEmpty());
        if (isChanged) save(chunk.getWorld());
    }

    // region Saving
    void start() {
        Bukkit.getWorlds().forEach(this::load);
    }

    @EventHandler
    public void onWorldLoad(WorldLoadEvent event) {
        load(event.getWorld());
    }

    @EventHandler
    public void onWorldUnload(WorldUnloadEvent event) {
        UUID world = event.getWorld().getUID();
        this.owners.keySet().removeIf(spot -> spot.world().equals(world));
    }

    private void load(World world) {
        PersistentDataContainer data = world.getPersistentDataContainer();
        for (String line : data.getOrDefault(KEY, PersistentDataType.LIST.strings(), List.of())) {
            String[] parts = line.split(" ");
            Spot spot = new Spot(
                    world.getUID(), Integer.parseInt(parts[1]), Integer.parseInt(parts[2]), Integer.parseInt(parts[3]));
            this.owners.put(spot, UUID.fromString(parts[0]));
        }
    }

    /** The data of a world belongs to the global region. */
    private void save(World world) {
        this.scheduler.runGlobal(() -> {
            List<String> lines = this.owners.entrySet().stream()
                    .filter(entry -> entry.getKey().world().equals(world.getUID()))
                    .map(entry -> entry.getValue() + " " + entry.getKey().x() + " "
                            + entry.getKey().y() + " " + entry.getKey().z())
                    .toList();
            world.getPersistentDataContainer().set(KEY, PersistentDataType.LIST.strings(), lines);
        });
    }
    // endregion
}
