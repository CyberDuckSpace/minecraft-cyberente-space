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
package de.datenente.cyberente.space.missions;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.lobby.LobbyGenerator;
import de.datenente.cyberente.space.npc.NpcMarker;
import de.datenente.cyberente.space.npc.NpcMarkers;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.event.world.WorldLoadEvent;
import org.bukkit.event.world.WorldUnloadEvent;
import org.bukkit.inventory.EquipmentSlot;

/**
 * Where the {@link Leader}s stand: one in each station and lobby. They are not saved with the world: each appears whenever
 * its chunk is loaded, so there is never a second one.
 */
public final class LeaderPosts implements Listener {

    private record Post(Leader leader, Location place) {

        boolean isIn(Chunk chunk) {
            return this.place.getWorld().equals(chunk.getWorld())
                    && this.place.getBlockX() >> 4 == chunk.getX()
                    && this.place.getBlockZ() >> 4 == chunk.getZ();
        }

        Spot spot() {
            return new Spot(this.place.getWorld().getUID(), this.leader);
        }
    }

    private record Spot(UUID world, Leader leader) {}

    /** A building with its place for the leaders. */
    private record Building(Leader.Home home, Location place) {}

    /** Buttons of the menu only work this close (blocks). */
    private static final double REACH = 10;

    private final TaskScheduler scheduler;
    private final LeaderFigure figure;
    private final MissionDesk desk;
    private final BooleanSupplier enabled;
    private final NpcMarkers markers;
    private final LeaderPlaces places;

    private final Set<Building> buildings = ConcurrentHashMap.newKeySet();
    private final Map<Spot, Post> posts = new ConcurrentHashMap<>();
    private final Map<Spot, Entity> figures = new ConcurrentHashMap<>();
    private final List<Consumer<Player>> talkListeners = new CopyOnWriteArrayList<>();

    LeaderPosts(
            TaskScheduler scheduler,
            Messages messages,
            MissionDesk desk,
            BooleanSupplier enabled,
            NpcMarkers markers,
            LeaderPlaces places) {
        this.scheduler = scheduler;
        this.figure = new LeaderFigure(messages);
        this.desk = desk;
        this.enabled = enabled;
        this.markers = markers;
        this.places = places;
    }

    // region Appearing
    /** A building is there, with this place for the leaders at home in it. One for each world. */
    public void open(Leader.Home home, Location place) {
        this.buildings.add(new Building(home, place));
        Leader.in(home).forEach(leader -> post(leader, place));
    }

    private void post(Leader leader, Location place) {
        Post post = new Post(leader, leader.beside(place));
        this.posts.put(post.spot(), post);
        this.places.put(leader, post.place());
        appear(post);
    }

    /** Somebody new, in every building of theirs that is there already. */
    void open(Leader leader) {
        this.buildings.stream()
                .filter(building -> building.home() == leader.home())
                .forEach(building -> post(leader, building.place()));
    }

    /** In a lobby everything is there from the start. */
    @EventHandler
    public void onWorldLoad(WorldLoadEvent event) {
        lobby(event.getWorld());
    }

    /** Every lobby has its leaders. Other worlds are ignored. */
    void lobby(World world) {
        if (LobbyGenerator.isLobby(world)) open(Leader.Home.LOBBY, LobbyGenerator.leaderPlace(world));
    }

    /** Missions were switched on or off. */
    public void switched(boolean on) {
        if (on) {
            this.posts.values().forEach(this::appear);
            return;
        }
        this.figures.values().forEach(figure -> this.scheduler.runOn(figure, figure::remove, null));
        this.figures.clear();
    }

    @EventHandler
    public void onChunkLoad(ChunkLoadEvent event) {
        for (Post post : this.posts.values()) {
            if (post.isIn(event.getChunk())) appear(post);
        }
    }

    @EventHandler
    public void onWorldUnload(WorldUnloadEvent event) {
        UUID world = event.getWorld().getUID();
        this.buildings.removeIf(building -> building.place().getWorld().getUID().equals(world));
        this.posts.keySet().removeIf(spot -> spot.world().equals(world));
        this.places.forget(world);
        this.figures.keySet().removeIf(spot -> spot.world().equals(world));
    }

    /** Entities can only be added once the chunk is completely loaded, so a tick later. */
    private void appear(Post post) {
        this.scheduler.runAtLater(post.place(), () -> spawn(post), 1L);
    }

    private void spawn(Post post) {
        if (!this.enabled.getAsBoolean() || !post.place().isChunkLoaded()) return;
        Entity present = this.figures.get(post.spot());
        if (present != null && present.isValid()) return;
        Entity spawned = this.figure.spawn(post.leader(), post.place());
        this.figures.put(post.spot(), spawned);
        this.markers.above(spawned, NpcMarker.MISSIONS, this.enabled);
    }
    // endregion

    // region For guides
    /** The one who stands in a world right now. On their region. */
    public Optional<Entity> present(World world, Leader leader) {
        return Optional.ofNullable(this.figures.get(new Spot(world.getUID(), leader)))
                .filter(Entity::isValid);
    }

    /**
     * A second figure of somebody for a single player, without missions and not saved. On the region of the place.
     *
     * @param before what else it needs before it is in the world
     */
    public Entity appear(Leader leader, Location place, Component name, Consumer<Entity> before) {
        return this.figure.spawn(leader, place, name, before);
    }
    // endregion

    // region Players
    /** @param listener gets everybody who talks to a leader, before the window opens; on their thread */
    public void onTalk(Consumer<Player> listener) {
        this.talkListeners.add(listener);
    }

    private Optional<Post> postOf(Entity entity) {
        return this.figures.entrySet().stream()
                .filter(figure -> figure.getValue().equals(entity))
                .findFirst()
                .map(figure -> this.posts.get(figure.getKey()));
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onTalk(PlayerInteractEntityEvent event) {
        Post post = postOf(event.getRightClicked()).orElse(null);
        if (post == null) return;
        // No trading
        event.setCancelled(true);
        Player player = event.getPlayer();
        if (event.getHand() != EquipmentSlot.HAND) return;
        this.talkListeners.forEach(listener -> listener.accept(player));
        this.desk.visit(player, new Talk(post.leader(), () -> isNear(player, post)));
    }

    private boolean isNear(Player player, Post post) {
        return this.enabled.getAsBoolean()
                && post.place().getWorld().equals(player.getWorld())
                && post.place().distanceSquared(player.getLocation()) <= REACH * REACH;
    }

    /** Players in creative mode could hurt it otherwise. */
    @EventHandler(ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        if (postOf(event.getEntity()).isPresent()) event.setCancelled(true);
    }
    // endregion
}
