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
package de.datenente.cyberente.space.bases;

import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.moon.station.Turn;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Stream;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.WorldUnloadEvent;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

/**
 * The small bases of each world, saved in the world itself. Side bases stay in it, broken ones only until they are built.
 * Changed on the global region, read from any thread.
 */
final class BaseRegistry implements Listener {

    private static final NamespacedKey BASES = SpaceKeys.of("small_bases");

    private static final NamespacedKey KIND = SpaceKeys.of("kind");
    private static final NamespacedKey NAME = SpaceKeys.of("name");
    private static final NamespacedKey LAYOUT = SpaceKeys.of("layout");

    /** x, floor, z, number of the turn, done, found, landing pad; the last one is new. */
    private static final NamespacedKey NUMBERS = SpaceKeys.of("numbers");

    private static final int PAD = 6;

    private static final NamespacedKey LOOK = SpaceKeys.of("look");

    private final Logger logger;
    private final Map<UUID, List<SmallBase>> bases = new ConcurrentHashMap<>();

    BaseRegistry(Logger logger) {
        this.logger = logger;
    }

    // region Reading
    /** Those that are known: empty before the world was asked for with {@link #load}. */
    List<SmallBase> of(World world) {
        return this.bases.getOrDefault(world.getUID(), List.of());
    }

    Stream<SmallBase> sideBases(World world) {
        return of(world).stream().filter(SmallBase::isSide);
    }

    /** The side base around this place. */
    Optional<SmallBase> sideBaseAt(World world, int x, int z, int distance) {
        return sideBases(world)
                .filter(base -> Math.abs(base.x() - x) <= distance && Math.abs(base.z() - z) <= distance)
                .findFirst();
    }

    /** On the global region. */
    List<SmallBase> load(World world) {
        return this.bases.computeIfAbsent(world.getUID(), unknown -> read(world));
    }

    private List<SmallBase> read(World world) {
        List<PersistentDataContainer> saved = world.getPersistentDataContainer()
                .getOrDefault(BASES, PersistentDataType.LIST.dataContainers(), List.of());
        List<SmallBase> found = new ArrayList<>();
        for (PersistentDataContainer data : saved) {
            try {
                found.add(read(data));
            } catch (RuntimeException ex) {
                this.logger.log(Level.WARNING, "A small base in world " + world.getName() + " cannot be read", ex);
            }
        }
        return List.copyOf(found);
    }

    private static SmallBase read(PersistentDataContainer data) {
        int[] numbers = data.get(NUMBERS, PersistentDataType.INTEGER_ARRAY);
        return new SmallBase(
                BaseKind.valueOf(data.get(KIND, PersistentDataType.STRING)),
                data.get(NAME, PersistentDataType.STRING),
                BaseLayout.valueOf(data.get(LAYOUT, PersistentDataType.STRING)),
                Turn.ALL.get(numbers[3]),
                numbers[0],
                numbers[1],
                numbers[2],
                data.get(LOOK, PersistentDataType.LONG),
                numbers[4] != 0,
                numbers[5] != 0,
                numbers.length > PAD && numbers[PAD] != 0);
    }

    @EventHandler
    public void onWorldUnload(WorldUnloadEvent event) {
        this.bases.remove(event.getWorld().getUID());
    }
    // endregion

    // region Changing
    /** Adds it, or takes the place of the one that is there. On the global region. */
    void save(World world, SmallBase base) {
        List<SmallBase> changed = new ArrayList<>(load(world));
        int index = index(changed, base);
        if (index < 0) changed.add(base);
        else changed.set(index, base);
        write(world, changed);
    }

    /** On the global region. */
    void remove(World world, SmallBase base) {
        write(world, load(world).stream().filter(known -> !known.isAt(base)).toList());
    }

    private static int index(List<SmallBase> bases, SmallBase base) {
        for (int index = 0; index < bases.size(); index++) {
            if (bases.get(index).isAt(base)) return index;
        }
        return -1;
    }

    private void write(World world, List<SmallBase> changed) {
        PersistentDataContainer data = world.getPersistentDataContainer();
        List<PersistentDataContainer> saved = changed.stream()
                .map(base -> write(data.getAdapterContext().newPersistentDataContainer(), base))
                .toList();
        data.set(BASES, PersistentDataType.LIST.dataContainers(), saved);
        this.bases.put(world.getUID(), List.copyOf(changed));
    }

    private static PersistentDataContainer write(PersistentDataContainer data, SmallBase base) {
        int[] numbers = {
            base.x(),
            base.floor(),
            base.z(),
            Turn.ALL.indexOf(base.turn()),
            base.isDone() ? 1 : 0,
            base.isFound() ? 1 : 0,
            base.hasPad() ? 1 : 0
        };
        data.set(KIND, PersistentDataType.STRING, base.kind().name());
        data.set(NAME, PersistentDataType.STRING, base.name());
        data.set(LAYOUT, PersistentDataType.STRING, base.layout().name());
        data.set(NUMBERS, PersistentDataType.INTEGER_ARRAY, numbers);
        data.set(LOOK, PersistentDataType.LONG, base.look());
        return data;
    }
    // endregion
}
