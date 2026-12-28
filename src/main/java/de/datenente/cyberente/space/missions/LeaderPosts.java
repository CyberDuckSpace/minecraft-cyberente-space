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
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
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
            return this.place.getBlockX() >> 4 == chunk.getX() && this.place.getBlockZ() >> 4 == chunk.getZ();
        }
    }

    /** Buttons of the menu only work this close (blocks). */
    private static final double REACH = 10;

    private final TaskScheduler scheduler;
    private final LeaderFigure figure;
    private final MissionDesk desk;
    private final BooleanSupplier enabled;

    /** By world. */
    private final Map<UUID, Post> posts = new ConcurrentHashMap<>();

    private final Map<UUID, Entity> figures = new ConcurrentHashMap<>();

    public LeaderPosts(TaskScheduler scheduler, Messages messages, MissionDesk desk, BooleanSupplier enabled) {
        this.scheduler = scheduler;
        this.figure = new LeaderFigure(messages);
        this.desk = desk;
        this.enabled = enabled;
    }

    // region Appearing
    /** The building of a leader is there, with this place for them. One for each world. */
    public void standAt(Leader leader, Location place) {
        Post post = new Post(leader, place);
        this.posts.put(place.getWorld().getUID(), post);
        appear(post);
    }

    /** In a lobby everything is there from the start. */
    @EventHandler
    public void onWorldLoad(WorldLoadEvent event) {
        lobby(event.getWorld());
    }

    /** Orion stands in every lobby. Other worlds are ignored. */
    void lobby(World world) {
        if (LobbyGenerator.isLobby(world)) standAt(Leader.ORION, LobbyGenerator.leaderPlace(world));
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
        Post post = this.posts.get(event.getWorld().getUID());
        if (post != null && post.isIn(event.getChunk())) appear(post);
    }

    @EventHandler
    public void onWorldUnload(WorldUnloadEvent event) {
        UUID world = event.getWorld().getUID();
        this.posts.remove(world);
        this.figures.remove(world);
    }

    /** Entities can only be added once the chunk is completely loaded, so a tick later. */
    private void appear(Post post) {
        this.scheduler.runAtLater(post.place(), () -> spawn(post), 1L);
    }

    private void spawn(Post post) {
        if (!this.enabled.getAsBoolean() || !post.place().isChunkLoaded()) return;
        UUID world = post.place().getWorld().getUID();
        Entity present = this.figures.get(world);
        if (present != null && present.isValid()) return;
        this.figures.put(world, this.figure.spawn(post.leader(), post.place()));
    }
    // endregion

    // region Players
    private boolean isLeader(Entity entity) {
        return entity.equals(this.figures.get(entity.getWorld().getUID()));
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onTalk(PlayerInteractEntityEvent event) {
        if (!isLeader(event.getRightClicked())) return;
        // No trading
        event.setCancelled(true);
        Player player = event.getPlayer();
        Post post = this.posts.get(player.getWorld().getUID());
        if (event.getHand() != EquipmentSlot.HAND || post == null) return;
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
        if (isLeader(event.getEntity())) event.setCancelled(true);
    }
    // endregion
}
