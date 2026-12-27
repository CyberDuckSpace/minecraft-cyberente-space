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
import de.datenente.cyberente.space.moon.station.MoonStation;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.event.world.WorldUnloadEvent;
import org.bukkit.inventory.EquipmentSlot;

/**
 * The person in the moon station who hands out missions. Not saved with the world: it appears whenever its chunk is
 * loaded, so there is never a second one.
 */
public final class MissionLeader implements Listener {

    /** Buttons of the menu only work this close (blocks). */
    private static final double REACH = 10;

    private final TaskScheduler scheduler;
    private final Messages messages;
    private final MoonStation station;
    private final MissionDesk desk;
    private final BooleanSupplier enabled;

    /** Places in the finished stations, by world. */
    private final Map<UUID, Location> places = new ConcurrentHashMap<>();

    private final Map<UUID, Villager> leaders = new ConcurrentHashMap<>();

    public MissionLeader(
            TaskScheduler scheduler,
            Messages messages,
            MoonStation station,
            MissionDesk desk,
            BooleanSupplier enabled) {
        this.scheduler = scheduler;
        this.messages = messages;
        this.station = station;
        this.desk = desk;
        this.enabled = enabled;
    }

    // region Appearing
    /** The station of a world is there. On the global region. */
    public void stationReady(World world) {
        this.station.leaderPlace(world).ifPresent(place -> {
            this.places.put(world.getUID(), place);
            appear(place);
        });
    }

    /** Missions were switched on or off. */
    public void switched(boolean on) {
        if (on) {
            this.places.values().forEach(this::appear);
            return;
        }
        this.leaders.values().forEach(leader -> this.scheduler.runOn(leader, leader::remove, null));
        this.leaders.clear();
    }

    @EventHandler
    public void onChunkLoad(ChunkLoadEvent event) {
        Location place = this.places.get(event.getWorld().getUID());
        if (place == null) return;
        Chunk chunk = event.getChunk();
        if (place.getBlockX() >> 4 == chunk.getX() && place.getBlockZ() >> 4 == chunk.getZ()) appear(place);
    }

    @EventHandler
    public void onWorldUnload(WorldUnloadEvent event) {
        UUID world = event.getWorld().getUID();
        this.places.remove(world);
        this.leaders.remove(world);
    }

    /** Entities can only be added once the chunk is completely loaded, so a tick later. */
    private void appear(Location place) {
        this.scheduler.runAtLater(place, () -> spawn(place), 1L);
    }

    private void spawn(Location place) {
        World world = place.getWorld();
        if (!this.enabled.getAsBoolean() || !place.isChunkLoaded()) return;
        Villager present = this.leaders.get(world.getUID());
        if (present != null && present.isValid()) return;
        this.leaders.put(world.getUID(), world.spawn(place, Villager.class, leader -> {
            leader.setPersistent(false);
            leader.setAI(false);
            leader.setInvulnerable(true);
            leader.setSilent(true);
            leader.setCollidable(false);
            leader.setGravity(false);
            leader.setAdult();
            leader.setVillagerType(Villager.Type.SNOW);
            leader.setProfession(Villager.Profession.CARTOGRAPHER);
            leader.customName(this.messages.text("mission.leader"));
            leader.setCustomNameVisible(true);
        }));
    }
    // endregion

    // region Players
    private boolean isLeader(Entity entity) {
        return entity.equals(this.leaders.get(entity.getWorld().getUID()));
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onTalk(PlayerInteractEntityEvent event) {
        if (!isLeader(event.getRightClicked())) return;
        // No trading
        event.setCancelled(true);
        Player player = event.getPlayer();
        if (event.getHand() == EquipmentSlot.HAND) this.desk.visit(player, () -> isNear(player));
    }

    private boolean isNear(Player player) {
        Location place = this.places.get(player.getWorld().getUID());
        return this.enabled.getAsBoolean()
                && place != null
                && place.distanceSquared(player.getLocation()) <= REACH * REACH;
    }

    /** Players in creative mode could hurt it otherwise. */
    @EventHandler(ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        if (isLeader(event.getEntity())) event.setCancelled(true);
    }
    // endregion
}
