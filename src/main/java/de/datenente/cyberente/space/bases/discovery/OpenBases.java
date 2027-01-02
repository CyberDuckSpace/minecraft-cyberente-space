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
package de.datenente.cyberente.space.bases.discovery;

import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.bases.OfficialBase;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.WorldUnloadEvent;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

/**
 * What everybody could use before bases had to be found: whoever has played by then knows these bases for ever, so nobody
 * loses anything. It is noted in the data of the world as long as finding is switched off, and the moment it is switched on.
 * Changed on the global region, read from any thread.
 */
final class OpenBases implements Listener {

    static final NamespacedKey OPEN = SpaceKeys.of("open_bases");
    static final NamespacedKey SINCE = SpaceKeys.of("discovery_since");

    /** So often a world is looked at before finding begins in it: a town needs a moment until it is known. */
    static final int SETTLED = 10;

    /**
     * @param since when finding was switched on, 0 as long as it is not
     * @param looks up to {@link #SETTLED}
     */
    private record Open(Set<String> bases, long since, int looks) {}

    private final LongSupplier clock;
    private final Map<UUID, Open> worlds = new ConcurrentHashMap<>();

    /** @param clock milliseconds like {@code Player#getFirstPlayed} */
    OpenBases(LongSupplier clock) {
        this.clock = clock;
    }

    /**
     * Whether somebody knows a base from before. While finding begins everybody does.
     *
     * @param firstPlayed 0 for somebody who is new
     */
    boolean isOpen(OfficialBase base, long firstPlayed) {
        Open open = this.worlds.get(base.place().getWorld().getUID());
        if (open == null || !open.bases().contains(base.id())) return false;
        return open.since() == 0 || firstPlayed > 0 && firstPlayed < open.since();
    }

    /**
     * Notes what is new. Call it again and again.
     *
     * @param isOn whether bases have to be found
     * @param usable the ids of those in this world that everybody can use
     */
    void look(World world, boolean isOn, Set<String> usable) {
        Open open = this.worlds.computeIfAbsent(world.getUID(), unknown -> read(world));
        if (isOn && open.since() != 0) return;
        PersistentDataContainer data = world.getPersistentDataContainer();
        Set<String> bases = open.bases();
        if (!bases.containsAll(usable)) {
            bases = new HashSet<>(bases);
            bases.addAll(usable);
            bases = Set.copyOf(bases);
            data.set(OPEN, PersistentDataType.LIST.strings(), List.copyOf(bases));
        }
        int looks = Math.min(SETTLED, open.looks() + 1);
        long since = isOn && looks == SETTLED ? this.clock.getAsLong() : 0;
        if (since != 0) data.set(SINCE, PersistentDataType.LONG, since);
        else if (open.since() != 0) data.remove(SINCE);
        this.worlds.put(world.getUID(), new Open(bases, since, looks));
    }

    private static Open read(World world) {
        PersistentDataContainer data = world.getPersistentDataContainer();
        return new Open(
                Set.copyOf(data.getOrDefault(OPEN, PersistentDataType.LIST.strings(), List.of())),
                data.getOrDefault(SINCE, PersistentDataType.LONG, 0L),
                0);
    }

    @EventHandler
    public void onWorldUnload(WorldUnloadEvent event) {
        this.worlds.remove(event.getWorld().getUID());
    }
}
