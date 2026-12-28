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
package de.datenente.cyberente.space.missions.rescue;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.missions.Assignment;
import de.datenente.cyberente.space.missions.FieldWork;
import de.datenente.cyberente.space.missions.MissionBoard;
import de.datenente.cyberente.space.missions.MissionCounter;
import de.datenente.cyberente.space.missions.MissionPlaces;
import de.datenente.cyberente.space.missions.Planet;
import de.datenente.cyberente.space.missions.combat.Enemies;
import de.datenente.cyberente.space.missions.combat.Squad;
import de.datenente.cyberente.space.missions.site.Site;
import de.datenente.cyberente.space.missions.site.Sites;
import de.datenente.cyberente.space.moon.station.LandingPads;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityRemoveEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.persistence.PersistentDataType;

/**
 * The prisoners of {@link PrisonerTask}. They wait below the roof of their camp until the guards are defeated and
 * somebody talks to them, then they follow. Home is the whole station with its landing pad.
 */
public final class PrisonerRescue extends RescueGroup {

    /** Prisoners and guards appear when the player is this close. */
    private static final double SIGHT = 40;

    /** On those who were freed, also inside a ship. */
    private static final NamespacedKey FREE_KEY = SpaceKeys.of("rescue_free");

    private static final int MAX_GROUP = 4;
    private static final int GUARDS = 3;

    private static final long CHECK_TICKS = 10L;

    /** Following: closer they stand, further away they catch up at once like pets, and then they wait (blocks). */
    private static final double CLOSE = 3;

    private static final double FAR = 12;
    private static final double LOST = 64;
    private static final double SPEED = 1.2;

    /** Places below the roof, see {@link Site#PRISON}. */
    private static final int[][] SPOTS = {{-1, -1}, {1, 1}, {1, -1}, {-1, 1}};

    private final Messages messages;
    private final MissionPlaces places;
    private final Sites sites;
    private final Enemies enemies;
    private final PrisonerFigure figure;

    /** Those who follow; readable from any thread, unlike the mark on them. */
    private final Set<UUID> free = ConcurrentHashMap.newKeySet();

    public PrisonerRescue(
            TaskScheduler scheduler,
            Messages messages,
            MissionPlaces places,
            Sites sites,
            Enemies enemies,
            MissionBoard board,
            MissionCounter counter) {
        super(scheduler, board, counter, SpaceKeys.of("rescue_prisoner"), MAX_GROUP, CHECK_TICKS);
        this.messages = messages;
        this.places = places;
        this.sites = sites;
        this.enemies = enemies;
        this.figure = new PrisonerFigure(messages);
    }

    // region Camp
    @Override
    public void look(Player player, Assignment assignment) {
        if (player.isDead() || missing(assignment) <= 0 && isEverybodyFree(assignment)) return;
        assignment
                .place(player.getWorld())
                .ifPresent(place -> this.sites.show(player, assignment, place, Site.PRISON, middle -> {
                    if (Bukkit.isOwnedByCurrentRegion(player) && FieldWork.isNear(player, place, SIGHT)) {
                        gather(player, assignment, middle);
                    }
                }));
    }

    private boolean isEverybodyFree(Assignment assignment) {
        return group(assignment).stream().allMatch(prisoner -> this.free.contains(prisoner.getUniqueId()));
    }

    /** On the region of the camp. */
    private void gather(Player player, Assignment assignment, Block middle) {
        int missing = missing(assignment);
        if (missing <= 0) return;
        boolean isFirst = group(assignment).isEmpty();
        for (int index = 0; index < missing; index++) {
            int[] spot = SPOTS[index % SPOTS.length];
            Location place =
                    middle.getRelative(spot[0], 0, spot[1]).getLocation().add(0.5, 0, 0.5);
            welcome(this.figure.spawn(place), assignment);
        }
        if (!isFirst) return;
        int guards = GUARDS - this.enemies.present(assignment);
        this.enemies.spawn(player, assignment, Squad.GUARDS, middle.getLocation(), guards, Runnable::run);
        this.messages.send(player, "mission.prisoner.found");
    }
    // endregion

    // region Following
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onTalk(PlayerInteractEntityEvent event) {
        Entity prisoner = event.getRightClicked();
        if (!isStray(prisoner)) return;
        // No trading
        event.setCancelled(true);
        if (event.getHand() == EquipmentSlot.HAND) talk(event.getPlayer(), prisoner);
    }

    private void talk(Player player, Entity prisoner) {
        Assignment assignment = assignmentOf(player, prisoner).orElse(null);
        if (assignment == null) {
            this.messages.send(player, "mission.prisoner.foreign");
        } else if (this.enemies.present(assignment) > 0) {
            this.messages.send(player, "mission.prisoner.guarded");
        } else if (!this.free.contains(prisoner.getUniqueId()) || !isWith(player, prisoner)) {
            List<Mob> all = group(assignment);
            all.forEach(mob -> this.scheduler.runOn(mob, () -> free(mob, player.getUniqueId()), null));
            this.messages.send(player, "mission.prisoner.free");
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_CELEBRATE, SoundCategory.NEUTRAL, 1f, 1f);
        }
    }

    /** They follow this player, also those who followed somebody else of the party. */
    private void free(Mob prisoner, UUID player) {
        follow(prisoner, player);
        prisoner.getPersistentDataContainer().set(FREE_KEY, PersistentDataType.BOOLEAN, true);
        this.free.add(prisoner.getUniqueId());
    }

    /** Runs twice a second for each prisoner. */
    @Override
    protected void accompany(Mob prisoner, Player owner) {
        if (!this.free.contains(prisoner.getUniqueId())) {
            // The guards go as well: with the next visit the camp is as it was, nobody gets past them by waiting
            if (!isAnybodyNear(prisoner, LOST)) leave(prisoner);
            return;
        }
        if (!isNear(owner, prisoner, LOST)) {
            prisoner.getPathfinder().stopPathfinding();
            return;
        }
        double distance = owner.getLocation().distance(prisoner.getLocation());
        if (distance <= CLOSE) {
            prisoner.getPathfinder().stopPathfinding();
        } else if (distance > FAR && isStanding(owner)) {
            prisoner.setFallDistance(0);
            prisoner.teleportAsync(owner.getLocation());
        } else {
            prisoner.getPathfinder().moveTo(owner, SPEED);
        }
    }

    /** Not in the air and not in a vehicle. */
    private static boolean isStanding(Entity owner) {
        return owner.isOnGround() && !owner.isInsideVehicle();
    }

    @Override
    protected boolean isHome(Location place) {
        return this.places
                .station(Planet.MARS, place.getWorld())
                .filter(station -> station.getWorld().equals(place.getWorld()))
                .filter(station -> Math.hypot(station.getX() - place.getX(), station.getZ() - place.getZ())
                        <= LandingPads.MARS_STATION_RADIUS)
                .isPresent();
    }

    @Override
    protected boolean mayBoard(Entity prisoner) {
        return prisoner.getPersistentDataContainer().has(FREE_KEY);
    }

    @Override
    protected void arrive(Mob prisoner) {
        PrisonerFigure.calm(prisoner);
        this.free.add(prisoner.getUniqueId());
    }

    @EventHandler
    public void onRemove(EntityRemoveEvent event) {
        forget(event.getEntity());
        this.free.remove(event.getEntity().getUniqueId());
    }
    // endregion

    /**
     * They are not invulnerable for the server, otherwise no tractor beam could take them. Only if the mission fails without
     * them they can die, but never through a player.
     */
    @EventHandler(ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        if (event.getCause() == DamageCause.KILL || event.getCause() == DamageCause.VOID) return;
        Entity prisoner = event.getEntity();
        if (!isStray(prisoner)) return;
        boolean isByPlayer = event.getDamageSource().getCausingEntity() instanceof Player;
        if (isByPlayer || !isIrreplaceable(prisoner)) event.setCancelled(true);
    }

    @EventHandler
    public void onDeath(EntityDeathEvent event) {
        mourn(event.getEntity());
    }
}
