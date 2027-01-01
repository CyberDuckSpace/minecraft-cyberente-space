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
package de.datenente.cyberente.space.town;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import org.bukkit.Bukkit;
import org.bukkit.World;

/**
 * The finished towns. They are also there while the feature is off, as a town stays in its world: who does something with them
 * asks the switch as well. Everything can be read from any thread.
 */
public final class Towns {

    /** Of the town as a warp and in {@code /bases}. */
    public static final String ID = "quakenburg";

    private final Map<UUID, TownPlace> finished = new ConcurrentHashMap<>();
    private final List<Consumer<TownPlace>> listeners = new CopyOnWriteArrayList<>();

    /** Runs {@code listener} on the global region for each town that is finished, also after a restart. */
    public void onReady(Consumer<TownPlace> listener) {
        this.listeners.add(listener);
    }

    public Optional<TownPlace> in(World world) {
        return Optional.ofNullable(this.finished.get(world.getUID()));
    }

    /** The one in the first loaded world that has one. */
    public Optional<TownPlace> first() {
        return Bukkit.getWorlds().stream().flatMap(world -> in(world).stream()).findFirst();
    }

    /** On the global region; tells of the same town only once. */
    void ready(TownPlace town) {
        if (town.equals(this.finished.put(town.world(), town))) return;
        this.listeners.forEach(listener -> listener.accept(town));
    }

    void forget(World world) {
        this.finished.remove(world.getUID());
    }
}
