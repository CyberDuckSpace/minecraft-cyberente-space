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
package de.datenente.cyberente.space.bases.own;

import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.moon.station.BlockPos;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Stream;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.WorldUnloadEvent;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

/** The {@link OwnBase}s of all worlds, saved in the data of their world: a deleted world takes its bases along. */
public final class OwnBases implements Listener {

    private static final NamespacedKey BASES = SpaceKeys.of("own_bases");

    private static final NamespacedKey ID = SpaceKeys.of("id");
    private static final NamespacedKey NAME = SpaceKeys.of("name");

    /** Both corners, then whether it has a warp. */
    private static final NamespacedKey NUMBERS = SpaceKeys.of("numbers");

    private static final NamespacedKey ARRIVAL = SpaceKeys.of("arrival");

    private final Logger logger;
    private final Map<UUID, List<OwnBase>> bases = new ConcurrentHashMap<>();

    public OwnBases(Logger logger) {
        this.logger = logger;
    }

    // region Reading
    /** Those that are known: empty before the world was asked for with {@link #load}. From any thread. */
    public List<OwnBase> of(World world) {
        return this.bases.getOrDefault(world.getUID(), List.of());
    }

    public Optional<OwnBase> at(Block block) {
        return of(block.getWorld()).stream()
                .filter(base -> base.contains(block))
                .findFirst();
    }

    /** A base in its world. */
    record Found(World world, OwnBase base) {}

    Stream<Found> all() {
        return Bukkit.getWorlds().stream().flatMap(world -> of(world).stream().map(base -> new Found(world, base)));
    }

    /** On the global region. */
    public List<OwnBase> load(World world) {
        return this.bases.computeIfAbsent(world.getUID(), unknown -> read(world));
    }

    private List<OwnBase> read(World world) {
        List<OwnBase> found = new ArrayList<>();
        for (PersistentDataContainer data : world.getPersistentDataContainer()
                .getOrDefault(BASES, PersistentDataType.LIST.dataContainers(), List.of())) {
            try {
                found.add(read(data));
            } catch (RuntimeException ex) {
                this.logger.log(Level.WARNING, "An own base in world " + world.getName() + " cannot be read", ex);
            }
        }
        return List.copyOf(found);
    }

    private static OwnBase read(PersistentDataContainer data) {
        int[] numbers = data.get(NUMBERS, PersistentDataType.INTEGER_ARRAY);
        List<Double> arrival = data.get(ARRIVAL, PersistentDataType.LIST.doubles());
        return new OwnBase(
                data.get(ID, PersistentDataType.STRING),
                data.get(NAME, PersistentDataType.STRING),
                new BlockPos(numbers[0], numbers[1], numbers[2]),
                new BlockPos(numbers[3], numbers[4], numbers[5]),
                new OwnBase.Arrival(
                        arrival.get(0),
                        arrival.get(1),
                        arrival.get(2),
                        arrival.get(3).floatValue()),
                numbers[6] != 0);
    }

    @EventHandler
    public void onWorldUnload(WorldUnloadEvent event) {
        this.bases.remove(event.getWorld().getUID());
    }
    // endregion

    // region Changing
    /** Adds it, or takes the place of the one with its id. On the global region. */
    void save(World world, OwnBase base) {
        List<OwnBase> changed = new ArrayList<>(load(world));
        changed.removeIf(other -> other.id().equals(base.id()));
        changed.add(base);
        write(world, changed);
    }

    /** On the global region. */
    void remove(World world, OwnBase base) {
        write(
                world,
                load(world).stream()
                        .filter(other -> !other.id().equals(base.id()))
                        .toList());
    }

    private void write(World world, List<OwnBase> changed) {
        PersistentDataContainer data = world.getPersistentDataContainer();
        List<PersistentDataContainer> saved = changed.stream()
                .map(base -> write(data.getAdapterContext().newPersistentDataContainer(), base))
                .toList();
        data.set(BASES, PersistentDataType.LIST.dataContainers(), saved);
        this.bases.put(world.getUID(), List.copyOf(changed));
    }

    private static PersistentDataContainer write(PersistentDataContainer data, OwnBase base) {
        BlockPos from = base.from();
        BlockPos to = base.to();
        OwnBase.Arrival arrival = base.arrival();
        data.set(ID, PersistentDataType.STRING, base.id());
        data.set(NAME, PersistentDataType.STRING, base.name());
        data.set(NUMBERS, PersistentDataType.INTEGER_ARRAY, new int[] {
            from.x(), from.y(), from.z(), to.x(), to.y(), to.z(), base.hasWarp() ? 1 : 0
        });
        data.set(ARRIVAL, PersistentDataType.LIST.doubles(), List.of(arrival.x(), arrival.y(), arrival.z(), (double)
                arrival.yaw()));
        return data;
    }
    // endregion
}
