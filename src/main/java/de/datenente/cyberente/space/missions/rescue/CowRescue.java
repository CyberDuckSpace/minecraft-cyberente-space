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
import de.datenente.cyberente.space.moon.MoonCows;
import de.datenente.cyberente.space.moon.MoonRules;
import de.datenente.cyberente.space.moon.meteor.Meteoroids;
import de.datenente.cyberente.space.moon.station.StationRooms;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Cow;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityRemoveEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

/** The stray moon cows of {@link RescueTask}; new ones appear if some die. Inside the station they are home. */
public final class CowRescue extends RescueGroup {

    /** The herd appears when the player is this close. */
    private static final double SIGHT = 40;

    private static final int MAX_HERD = 6;

    /** Tries to find natural ground for a cow, further away each time. */
    private static final int ATTEMPTS = 60;

    private static final int MIN_SPREAD = 3;
    private static final int ATTEMPTS_PER_BLOCK = 4;

    /** One of this many looks (every 2 seconds) brings a meteoroid while there is a herd. */
    private static final int THREAT_CHANCE = 5;

    private static final long CHECK_TICKS = 20L;

    /** Cows see wheat from this far away (blocks), like all cows. */
    private static final double WHEAT_REACH = 10;

    private final Messages messages;
    private final MoonCows cows;
    private final Meteoroids meteoroids;
    private final StationRooms air;
    private final HerdGlow glow;
    private final MissionPlaces places;

    /** Those who are led at the moment; readable from any thread. */
    private final Set<UUID> led = ConcurrentHashMap.newKeySet();

    public CowRescue(
            TaskScheduler scheduler,
            Messages messages,
            MoonCows cows,
            Meteoroids meteoroids,
            StationRooms air,
            HerdGlow glow,
            MissionPlaces places,
            MissionBoard board,
            MissionCounter counter) {
        super(scheduler, board, counter, SpaceKeys.of("rescue_cow"), MAX_HERD, CHECK_TICKS);
        this.messages = messages;
        this.cows = cows;
        this.meteoroids = meteoroids;
        this.air = air;
        this.glow = glow;
        this.places = places;
    }

    @Override
    public void look(Player player, Assignment assignment) {
        if (!MoonRules.isMoon(player.getWorld())) return;
        List<Mob> herd = group(assignment);
        assignment
                .place(player.getWorld())
                .filter(place -> FieldWork.isNear(player, place, SIGHT))
                .filter(place -> missing(assignment) > 0)
                .ifPresent(place -> this.scheduler.runAt(place, () -> gather(player, assignment, place)));
        ThreadLocalRandom random = ThreadLocalRandom.current();
        if (herd.isEmpty() || random.nextInt(THREAT_CHANCE) != 0) return;
        Mob threatened = herd.get(random.nextInt(herd.size()));
        this.scheduler.runOn(threatened, () -> this.meteoroids.threaten(threatened.getLocation()), null);
    }

    // region Herd
    /** On the region of the place. */
    private void gather(Player player, Assignment assignment, Location place) {
        if (!place.isChunkLoaded()) return;
        boolean isNew = group(assignment).isEmpty();
        if (isNew && !this.places.mayUse(place, () -> assignment.place(place.getWorld()))) return;
        int missing = missing(assignment);
        ThreadLocalRandom random = ThreadLocalRandom.current();
        int found = 0;
        for (int attempt = 0; attempt < ATTEMPTS && found < missing; attempt++) {
            int spread = MIN_SPREAD + attempt / ATTEMPTS_PER_BLOCK;
            int x = place.getBlockX() + random.nextInt(-spread, spread + 1);
            int z = place.getBlockZ() + random.nextInt(-spread, spread + 1);
            Cow cow = this.cows.spawnOnGround(place.getWorld(), x, z).orElse(null);
            if (cow == null) continue;
            cow.customName(this.messages.text("mission.rescue.cow"));
            welcome(cow, assignment);
            found++;
        }
        if (found > 0) this.messages.send(player, "mission.rescue.found");
    }

    @Override
    protected void arrive(Mob mob) {
        if (mob instanceof Cow cow) this.cows.prepare(cow);
        // Before the update it glowed for everybody
        mob.setGlowing(false);
    }

    @Override
    protected void welcomed(Mob mob, StrayMark mark) {
        this.glow.follow(mob, mark);
    }

    @Override
    protected boolean isHome(Location place) {
        return this.air.isInside(place);
    }

    @Override
    protected boolean isUnderway(Entity stray) {
        return this.led.contains(stray.getUniqueId());
    }

    /** Runs every second for each cow. */
    @Override
    protected void accompany(Mob mob, Player owner) {
        if (isLed(mob)) this.led.add(mob.getUniqueId());
        else this.led.remove(mob.getUniqueId());
    }

    private boolean isLed(Mob mob) {
        if (mob.isLeashed() && mob.getLeashHolder() instanceof Player) return true;
        return workersNear(mob, WHEAT_REACH).stream().anyMatch(CowRescue::isHoldingWheat);
    }

    private static boolean isHoldingWheat(Player player) {
        PlayerInventory inventory = player.getInventory();
        return inventory.getItemInMainHand().getType() == Material.WHEAT
                || inventory.getItemInOffHand().getType() == Material.WHEAT;
    }

    /** The lead stays here. */
    @Override
    protected void beforeLeaving(Mob mob) {
        if (!mob.isLeashed()) return;
        mob.setLeashHolder(null);
        mob.getWorld().dropItemNaturally(mob.getLocation(), ItemStack.of(Material.LEAD));
    }
    // endregion

    // region Events
    @EventHandler
    public void onRemove(EntityRemoveEvent event) {
        forget(event.getEntity());
        this.led.remove(event.getEntity().getUniqueId());
        this.glow.end(event.getEntity());
    }

    /** Nobody hits them by accident. */
    @EventHandler(ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent event) {
        if (event.getDamager() instanceof Player && isStray(event.getEntity())) event.setCancelled(true);
    }

    /** New ones appear for the dead, if the mission goes on: they are no source of food and leather. */
    @EventHandler
    public void onDeath(EntityDeathEvent event) {
        if (!isStray(event.getEntity())) return;
        event.getDrops().clear();
        event.setDroppedExp(0);
        mourn(event.getEntity());
    }
    // endregion
}
