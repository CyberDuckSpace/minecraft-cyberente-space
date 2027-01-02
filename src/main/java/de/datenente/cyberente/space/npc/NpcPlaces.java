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
package de.datenente.cyberente.space.npc;

import com.destroystokyo.paper.event.entity.EntityAddToWorldEvent;
import de.datenente.cyberente.npc.NpcKind;
import de.datenente.cyberente.npc.Npcs;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.SpaceKeys;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.gson.GsonComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mannequin;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.WorldLoadEvent;
import org.bukkit.event.world.WorldUnloadEvent;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

/**
 * Where admins have placed NPCs of some kinds, also while their chunks are not loaded: for the menus of the bases. Core does
 * not say so. Saved in the data of the world.
 */
public final class NpcPlaces implements Listener {

    private static final NamespacedKey PLACES = SpaceKeys.of("npc_places");

    private static final NamespacedKey ID = SpaceKeys.of("id");
    private static final NamespacedKey KIND = SpaceKeys.of("kind");
    private static final NamespacedKey NAME = SpaceKeys.of("name");
    private static final NamespacedKey PLACE = SpaceKeys.of("place");

    private static final long LOOK_TICKS = 2 * 20;
    private static final int CHUNK_BITS = 4;

    /** An NPC at its place. */
    public record Placed(UUID id, String kind, Component name, Location place) {}

    private final TaskScheduler scheduler;
    private final Npcs npcs;
    private final Map<String, NpcKind> kinds = new ConcurrentHashMap<>();
    private final Map<UUID, Placed> placed = new ConcurrentHashMap<>();
    private final Set<Entity> figures = StationNpcs.figures();

    public NpcPlaces(TaskScheduler scheduler, Npcs npcs) {
        this.scheduler = scheduler;
        this.npcs = npcs;
    }

    /** From now on those of this kind are known. */
    public void watch(NpcKind kind) {
        this.kinds.put(kind.id(), kind);
    }

    /** From any thread. */
    public Stream<Placed> all() {
        return this.placed.values().stream();
    }

    // region Looking
    public void start() {
        Bukkit.getWorlds().forEach(this::load);
        this.scheduler.runGlobalTimer(task -> look(), LOOK_TICKS, LOOK_TICKS);
    }

    @EventHandler
    public void onAdd(EntityAddToWorldEvent event) {
        if (event.getEntity() instanceof Mannequin npc && this.npcs.isNpc(npc)) {
            synchronized (this.figures) {
                this.figures.add(npc);
            }
        }
    }

    /** An admin can move them, take them away or give them something else to do at any time. On the global region. */
    private void look() {
        List<Entity> loaded;
        synchronized (this.figures) {
            loaded = List.copyOf(this.figures);
        }
        for (Entity npc : loaded) this.scheduler.runOn(npc, () -> look(npc), null);
        for (Placed known : this.placed.values()) {
            Location place = known.place();
            if (isLoaded(place)) this.scheduler.runAt(place, () -> forgetIfGone(known));
        }
    }

    private static boolean isLoaded(Location place) {
        return place.getWorld().isChunkLoaded(place.getBlockX() >> CHUNK_BITS, place.getBlockZ() >> CHUNK_BITS);
    }

    private void look(Entity npc) {
        if (!npc.isValid()) return;
        Placed now = this.npcs
                .kindOf(npc)
                .map(this.kinds::get)
                .flatMap(kind -> this.npcs
                        .lookOf(npc, kind)
                        .map(look -> new Placed(npc.getUniqueId(), kind.id(), look.name(), npc.getLocation())))
                .orElse(null);
        Placed before = now == null ? this.placed.remove(npc.getUniqueId()) : this.placed.put(npc.getUniqueId(), now);
        if (!Optional.ofNullable(now).equals(Optional.ofNullable(before))) save(npc.getWorld());
    }

    /** On the region of the place. */
    private void forgetIfGone(Placed known) {
        if (!isLoaded(known.place()) || !known.place().getChunk().isEntitiesLoaded()) return;
        if (Bukkit.getEntity(known.id()) != null) return;
        if (this.placed.remove(known.id(), known)) save(known.place().getWorld());
    }
    // endregion

    // region Saving
    @EventHandler
    public void onWorldLoad(WorldLoadEvent event) {
        load(event.getWorld());
    }

    @EventHandler
    public void onWorldUnload(WorldUnloadEvent event) {
        this.placed
                .values()
                .removeIf(known -> event.getWorld().equals(known.place().getWorld()));
    }

    private void load(World world) {
        world
                .getPersistentDataContainer()
                .getOrDefault(PLACES, PersistentDataType.LIST.dataContainers(), List.of())
                .stream()
                .map(data -> read(world, data))
                .forEach(known -> this.placed.put(known.id(), known));
    }

    private static Placed read(World world, PersistentDataContainer data) {
        List<Double> place = data.getOrDefault(PLACE, PersistentDataType.LIST.doubles(), List.of(0.0, 0.0, 0.0));
        return new Placed(
                UUID.fromString(data.getOrDefault(ID, PersistentDataType.STRING, "")),
                data.getOrDefault(KIND, PersistentDataType.STRING, ""),
                GsonComponentSerializer.gson().deserialize(data.getOrDefault(NAME, PersistentDataType.STRING, "\"\"")),
                new Location(world, place.get(0), place.get(1), place.get(2)));
    }

    /** The data of a world belongs to the global region. */
    private void save(World world) {
        this.scheduler.runGlobal(() -> {
            PersistentDataContainer data = world.getPersistentDataContainer();
            List<PersistentDataContainer> saved = this.placed.values().stream()
                    .filter(known -> world.equals(known.place().getWorld()))
                    .map(known -> write(data.getAdapterContext().newPersistentDataContainer(), known))
                    .toList();
            if (saved.isEmpty()) data.remove(PLACES);
            else data.set(PLACES, PersistentDataType.LIST.dataContainers(), saved);
        });
    }

    private static PersistentDataContainer write(PersistentDataContainer data, Placed known) {
        Location place = known.place();
        data.set(ID, PersistentDataType.STRING, known.id().toString());
        data.set(KIND, PersistentDataType.STRING, known.kind());
        data.set(NAME, PersistentDataType.STRING, GsonComponentSerializer.gson().serialize(known.name()));
        data.set(PLACE, PersistentDataType.LIST.doubles(), List.of(place.x(), place.y(), place.z()));
        return data;
    }
    // endregion
}
