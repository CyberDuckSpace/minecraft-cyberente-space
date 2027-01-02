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
import com.google.common.collect.MapMaker;
import de.datenente.cyberente.npc.ClickNpcListener;
import de.datenente.cyberente.npc.ClickNpcs;
import de.datenente.cyberente.npc.NpcKind;
import de.datenente.cyberente.npc.NpcLook;
import de.datenente.cyberente.npc.NpcRole;
import de.datenente.cyberente.npc.Npcs;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.SpaceKeys;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.WorldUnloadEvent;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;

/**
 * All {@link StationNpc}s. The NPCs of Core do most of it: click, protection, look at players, greeting, clothes. This
 * adds the figure with the skin of the pack and NPCs that stand somewhere by themselves.
 */
public final class StationNpcs implements Listener, NpcRole {

    private static final String MARK = "station_npc";

    /** Holds the job of an NPC. Never change it: placed NPCs would lose their job. */
    static final NamespacedKey MARK_KEY = SpaceKeys.of(MARK);

    /** The place of an NPC in the format of {@link ClickNpcs}, which brings those with a place to life. */
    private static final NamespacedKey PLACE_KEY = SpaceKeys.of("network_npc_place");

    /**
     * A job is the id of the person with one of these behind it. Without one it was placed with {@code /shop npc} up to 0.2.10,
     * see {@link PlacedPerson}.
     */
    private static final String STANDING = "@station";

    private static final String PACK_FIGURE = "@pack";
    private static final char SEPARATOR = '@';

    private static final long KEEP_TICKS = 20;

    private final Plugin plugin;
    private final TaskScheduler scheduler;
    private final NpcViewers viewers;
    private final NpcMarkers markers;

    private final Map<String, StationNpc> npcs = new ConcurrentHashMap<>();
    private final List<Consumer<Player>> talkListeners = new CopyOnWriteArrayList<>();
    private final Set<Entity> lookedAfter = figures();

    public StationNpcs(Plugin plugin, TaskScheduler scheduler, NpcViewers viewers, NpcMarkers markers) {
        this.plugin = plugin;
        this.scheduler = scheduler;
        this.viewers = viewers;
        this.markers = markers;
    }

    /** Once, before the first world is loaded. */
    public void start() {
        PluginManager events = this.plugin.getServer().getPluginManager();
        events.registerEvents(this, this.plugin);
        // Clicks and protection
        events.registerEvents(
                new ClickNpcListener(new ClickNpcs(this.scheduler, MARK, this), this::click), this.plugin);
        this.scheduler.runGlobalTimer(task -> this.npcs.values().forEach(StationNpc::keep), KEEP_TICKS, KEEP_TICKS);
    }

    /**
     * Adds a person; it stands nowhere yet.
     *
     * @param enabled whether it stands in its places at the moment; asked again and again
     * @param onClick gets the player, on the player's thread; also for NPCs admins have placed while it is off
     */
    public StationNpc add(NpcPerson person, BooleanSupplier enabled, Consumer<Player> onClick) {
        StationNpc npc = new StationNpc(this, person, enabled, onClick);
        this.npcs.put(npc.id(), npc);
        return npc;
    }

    /**
     * From now on admins place this person with {@code /npc create <kind>}. Those placed before there was {@code /npc} are
     * handed over to Core.
     *
     * @param kind never change it: NPCs would lose what they do
     */
    public NpcKind offer(StationNpc npc, Npcs core, String kind, NpcJob job) {
        PlacedPerson placed = new PlacedPerson(this, core, kind, npc, job);
        core.register(placed);
        this.plugin.getServer().getPluginManager().registerEvents(placed, this.plugin);
        return placed;
    }

    /** @param listener gets everybody who talks to one of them, before the window opens; on their thread */
    public void onTalk(Consumer<Player> listener) {
        this.talkListeners.add(listener);
    }

    private void click(Player player, String job) {
        StationNpc npc = this.npcs.get(idOf(job));
        if (npc == null) return;
        this.talkListeners.forEach(listener -> listener.accept(player));
        npc.click(player);
    }

    // region Figures
    /** On the region of the place. */
    Mannequin spawn(StationNpc npc, Location place) {
        return place.getWorld().spawn(place, Mannequin.class, figure -> {
            PackFigure.prepare(figure);
            PersistentDataContainer data = figure.getPersistentDataContainer();
            data.set(MARK_KEY, PersistentDataType.STRING, npc.id() + STANDING);
            data.set(PLACE_KEY, PersistentDataType.LIST.doubles(), List.of(place.x(), place.y(), place.z()));
        });
    }

    @EventHandler
    public void onAdd(EntityAddToWorldEvent event) {
        if (!(event.getEntity() instanceof Mannequin figure)) return;
        String job = figure.getPersistentDataContainer().get(MARK_KEY, PersistentDataType.STRING);
        if (job == null || job.endsWith(PACK_FIGURE)) return;
        StationNpc npc = this.npcs.get(idOf(job));
        if (npc == null || !this.lookedAfter.add(figure)) return;
        addPackFigure(figure, npc.person(), new Standing(npc));
        addMarker(figure, npc, () -> true);
    }

    /**
     * For those somebody looks after already. A figure comes into the world a second time if its chunk is loaded again before the server
     * has forgotten it: everything around it would be there twice. Forgets those that are gone for good.
     */
    static Set<Entity> figures() {
        return Collections.newSetFromMap(new MapMaker().weakKeys().makeMap());
    }

    /** @param role what the second figure is */
    void addPackFigure(Mannequin figure, NpcPerson person, PackFigure.Role role) {
        PackFigure second = new PackFigure(this.plugin, this.scheduler, this.viewers, figure, person, role);
        this.scheduler.runOnTimer(figure, second, null, 1, PackFigure.PERIOD_TICKS);
    }

    /**
     * What it does floats over the head while it does it.
     *
     * @param isOne whether the figure is this NPC right now
     */
    void addMarker(Mannequin figure, StationNpc npc, BooleanSupplier isOne) {
        this.markers.above(figure, npc.person().marker(), () -> npc.isOpen() && isOne.getAsBoolean());
    }

    /** One that stands somewhere by itself: a click on either figure is the same. */
    private record Standing(StationNpc npc) implements PackFigure.Role {

        @Override
        public Optional<NpcLook> look() {
            return Optional.of(this.npc.person().look());
        }

        @Override
        public void mark(Mannequin figure) {
            figure.getPersistentDataContainer().set(MARK_KEY, PersistentDataType.STRING, this.npc.id() + PACK_FIGURE);
        }
    }

    static String idOf(String job) {
        int end = job.indexOf(SEPARATOR);
        return end < 0 ? job : job.substring(0, end);
    }

    @EventHandler
    public void onWorldUnload(WorldUnloadEvent event) {
        this.npcs.values().forEach(npc -> npc.forget(event.getWorld()));
    }

    TaskScheduler scheduler() {
        return this.scheduler;
    }
    // endregion

    // region Role
    /** Of the figure without the pack. */
    @Override
    public NpcLook look(String job) {
        String id = idOf(job);
        StationNpc npc = this.npcs.get(id);
        // Placed by another version of the plugin
        if (npc == null) return new NpcLook(Component.text(id), Component.empty(), null);
        return npc.person().look();
    }

    @Override
    public Optional<Component> greeting(Player player, String job) {
        return Optional.ofNullable(this.npcs.get(idOf(job)))
                .map(npc -> npc.person().greeting().apply(player));
    }

    @Override
    public boolean sees(Player player) {
        return !this.viewers.hidden().test(player);
    }
    // endregion
}
