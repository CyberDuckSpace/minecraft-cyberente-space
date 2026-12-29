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
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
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
 * Those of a {@link CampTask}. They wait below the roof of their camp until its guards are defeated and somebody talks to them,
 * then they follow, on foot or in a ship. Home is the whole station with its landing pads.
 */
public abstract class CampRescue extends RescueGroup {

    /** What every rescue needs. */
    public record Services(
            TaskScheduler scheduler,
            Messages messages,
            MissionPlaces places,
            Sites sites,
            Enemies enemies,
            MissionBoard board,
            MissionCounter counter) {}

    /**
     * @param radius of the station with its landing pads (blocks)
     * @param guards how many
     */
    record Camp(Planet planet, double radius, Site site, Squad squad, int guards) {}

    /** What the player hears. */
    record Texts(String found, String guarded, String free, String foreign) {}

    /** They and their guards appear when the player is this close. */
    private static final double SIGHT = 40;

    /** On those who were freed, also inside a ship. */
    private static final NamespacedKey FREE_KEY = SpaceKeys.of("rescue_free");

    private static final int MAX_GROUP = 4;

    private static final long CHECK_TICKS = 10L;

    /** Following: closer they stand, further away they catch up at once like pets, and then they wait (blocks). */
    private static final double CLOSE = 3;

    private static final double FAR = 12;
    private static final double LOST = 64;
    private static final double SPEED = 1.2;

    /** Places below the roof of a camp. */
    private static final int[][] SPOTS = {{-1, -1}, {1, 1}, {1, -1}, {-1, 1}};

    private final Messages messages;
    private final MissionPlaces places;
    private final Sites sites;
    private final Enemies enemies;
    private final Camp camp;
    private final Texts texts;

    /** Those who follow; readable from any thread, unlike the mark on them. */
    private final Set<UUID> free = ConcurrentHashMap.newKeySet();

    /** @param key another one for each kind of group */
    CampRescue(Services services, NamespacedKey key, Camp camp, Texts texts) {
        super(services.scheduler(), services.board(), services.counter(), key, MAX_GROUP, CHECK_TICKS);
        this.messages = services.messages();
        this.places = services.places();
        this.sites = services.sites();
        this.enemies = services.enemies();
        this.camp = camp;
        this.texts = texts;
    }

    /** One that waits in the camp; it neither runs away nor goes for a walk. On the region of the place. */
    abstract Mob spawn(Location place, Assignment assignment);

    /** It waits and follows and does nothing else. Not saved with the entity, so also after a flight. */
    static void calm(Mob mob) {
        Bukkit.getMobGoals().removeAllGoals(mob);
    }

    /** It is free. On its region. */
    abstract void thank(Player player);

    // region Camp
    @Override
    public void look(Player player, Assignment assignment) {
        if (player.isDead() || missing(assignment) <= 0 && isEverybodyFree(assignment)) return;
        assignment
                .place(player.getWorld())
                .ifPresent(place -> this.sites.show(player, assignment, place, this.camp.site(), middle -> {
                    if (Bukkit.isOwnedByCurrentRegion(player) && FieldWork.isNear(player, place, SIGHT)) {
                        gather(player, assignment, middle);
                    }
                }));
    }

    private boolean isEverybodyFree(Assignment assignment) {
        return group(assignment).stream().allMatch(stray -> this.free.contains(stray.getUniqueId()));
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
            welcome(spawn(place, assignment), assignment);
        }
        if (!isFirst) return;
        int guards = this.camp.guards() - this.enemies.present(assignment);
        this.enemies.spawn(player, assignment, this.camp.squad(), middle.getLocation(), guards, Runnable::run);
        this.messages.send(player, this.texts.found());
    }
    // endregion

    // region Following
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onTalk(PlayerInteractEntityEvent event) {
        Entity stray = event.getRightClicked();
        if (!isStray(stray)) return;
        // No trading, feeding or taming
        event.setCancelled(true);
        if (event.getHand() == EquipmentSlot.HAND) talk(event.getPlayer(), stray);
    }

    private void talk(Player player, Entity stray) {
        Assignment assignment = assignmentOf(player, stray).orElse(null);
        if (assignment == null) {
            this.messages.send(player, this.texts.foreign());
        } else if (this.enemies.present(assignment) > 0) {
            this.messages.send(player, this.texts.guarded());
        } else if (!this.free.contains(stray.getUniqueId()) || !isWith(player, stray)) {
            List<Mob> all = group(assignment);
            all.forEach(mob -> this.scheduler.runOn(mob, () -> free(mob, player.getUniqueId()), null));
            this.messages.send(player, this.texts.free());
            thank(player);
        }
    }

    /** They follow this player, also those who followed somebody else of the party. */
    private void free(Mob stray, UUID player) {
        follow(stray, player);
        stray.getPersistentDataContainer().set(FREE_KEY, PersistentDataType.BOOLEAN, true);
        this.free.add(stray.getUniqueId());
    }

    /** Runs twice a second for each stray. */
    @Override
    protected void accompany(Mob stray, Player owner) {
        if (!this.free.contains(stray.getUniqueId())) {
            // The guards go as well: with the next visit the camp is as it was, nobody gets past them by waiting
            if (!isAnybodyNear(stray, LOST)) leave(stray);
            return;
        }
        if (!isNear(owner, stray, LOST)) {
            stray.getPathfinder().stopPathfinding();
            return;
        }
        double distance = owner.getLocation().distance(stray.getLocation());
        if (distance <= CLOSE) {
            stray.getPathfinder().stopPathfinding();
        } else if (distance > FAR && isStanding(owner)) {
            stray.setFallDistance(0);
            stray.teleportAsync(owner.getLocation());
        } else {
            stray.getPathfinder().moveTo(owner, SPEED);
        }
    }

    /** Not in the air and not in a vehicle. */
    private static boolean isStanding(Entity owner) {
        return owner.isOnGround() && !owner.isInsideVehicle();
    }

    @Override
    protected boolean isHome(Location place) {
        return this.places
                .station(this.camp.planet(), place.getWorld())
                .filter(station -> station.getWorld().equals(place.getWorld()))
                .filter(station ->
                        Math.hypot(station.getX() - place.getX(), station.getZ() - place.getZ()) <= this.camp.radius())
                .isPresent();
    }

    @Override
    protected boolean isUnderway(Entity stray) {
        return this.free.contains(stray.getUniqueId());
    }

    @Override
    protected boolean mayBoard(Entity stray) {
        return stray.getPersistentDataContainer().has(FREE_KEY);
    }

    @Override
    protected void arrive(Mob stray) {
        calm(stray);
        this.free.add(stray.getUniqueId());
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
        Entity stray = event.getEntity();
        if (!isStray(stray)) return;
        boolean isByPlayer = event.getDamageSource().getCausingEntity() instanceof Player;
        if (isByPlayer || !isIrreplaceable(stray)) event.setCancelled(true);
    }

    @EventHandler
    public void onDeath(EntityDeathEvent event) {
        mourn(event.getEntity());
    }
}
