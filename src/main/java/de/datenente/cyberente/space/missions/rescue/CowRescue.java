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
import de.datenente.cyberente.space.missions.Assignment;
import de.datenente.cyberente.space.missions.FieldWork;
import de.datenente.cyberente.space.missions.Mission;
import de.datenente.cyberente.space.missions.MissionBoard;
import de.datenente.cyberente.space.missions.MissionDesk;
import de.datenente.cyberente.space.moon.MoonCows;
import de.datenente.cyberente.space.moon.MoonRules;
import de.datenente.cyberente.space.moon.meteor.Meteoroids;
import de.datenente.cyberente.space.moon.station.StationRooms;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicBoolean;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.entity.Cow;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityRemoveEvent;
import org.bukkit.inventory.ItemStack;

/**
 * The stray moon cows of {@link RescueTask}. They appear when their player comes to the place, and again if some die.
 * Inside the station each one is counted and picked up. They are not saved: nothing is left when the player leaves.
 */
public final class CowRescue implements FieldWork, Listener {

    /** The herd appears when the player is this close. */
    private static final double SIGHT = 40;

    /** At most this many at a time, a stage can have more. */
    private static final int MAX_HERD = 6;

    /** Tries to find natural ground for a cow, further away each time. */
    private static final int ATTEMPTS = 60;

    private static final int MIN_SPREAD = 3;
    private static final int ATTEMPTS_PER_BLOCK = 4;

    /** One of this many looks (every 2 seconds) brings a meteoroid while there is a herd. */
    private static final int THREAT_CHANCE = 5;

    private static final long CHECK_TICKS = 20L;

    /** @param arriving whether it is being counted at the moment */
    private record Stray(Cow cow, UUID owner, Mission mission, AtomicBoolean arriving) {

        boolean belongsTo(Assignment assignment) {
            return this.owner.equals(assignment.player()) && this.mission.equals(assignment.mission());
        }
    }

    private final TaskScheduler scheduler;
    private final Messages messages;
    private final MoonCows cows;
    private final Meteoroids meteoroids;
    private final StationRooms air;
    private final MissionBoard board;
    private final MissionDesk desk;
    private final Map<UUID, Stray> strays = new ConcurrentHashMap<>();

    public CowRescue(
            TaskScheduler scheduler,
            Messages messages,
            MoonCows cows,
            Meteoroids meteoroids,
            StationRooms air,
            MissionBoard board,
            MissionDesk desk) {
        this.scheduler = scheduler;
        this.messages = messages;
        this.cows = cows;
        this.meteoroids = meteoroids;
        this.air = air;
        this.board = board;
        this.desk = desk;
    }

    @Override
    public void look(Player player, Assignment assignment) {
        if (!MoonRules.isMoon(player.getWorld())) return;
        List<Stray> herd = herd(assignment);
        assignment
                .place(player.getWorld())
                .filter(place -> FieldWork.isNear(player, place, SIGHT))
                .filter(place -> missing(assignment) > 0)
                .ifPresent(place -> this.scheduler.runAt(place, () -> gather(player, assignment, place)));
        ThreadLocalRandom random = ThreadLocalRandom.current();
        if (herd.isEmpty() || random.nextInt(THREAT_CHANCE) != 0) return;
        Cow threatened = herd.get(random.nextInt(herd.size())).cow();
        this.scheduler.runOn(threatened, () -> this.meteoroids.threaten(threatened.getLocation()), null);
    }

    // region Herd
    private List<Stray> herd(Assignment assignment) {
        return this.strays.values().stream()
                .filter(stray -> stray.belongsTo(assignment))
                .toList();
    }

    private int missing(Assignment assignment) {
        return Math.min(assignment.missing(), MAX_HERD) - herd(assignment).size();
    }

    /** On the region of the place. */
    private void gather(Player player, Assignment assignment, Location place) {
        int missing = missing(assignment);
        ThreadLocalRandom random = ThreadLocalRandom.current();
        int found = 0;
        for (int attempt = 0; attempt < ATTEMPTS && found < missing; attempt++) {
            int spread = MIN_SPREAD + attempt / ATTEMPTS_PER_BLOCK;
            int x = place.getBlockX() + random.nextInt(-spread, spread + 1);
            int z = place.getBlockZ() + random.nextInt(-spread, spread + 1);
            Cow cow = this.cows.spawnOnGround(place.getWorld(), x, z).orElse(null);
            if (cow == null) continue;
            welcome(cow, assignment);
            found++;
        }
        if (found > 0) this.messages.send(player, "mission.rescue.found");
    }

    private void welcome(Cow cow, Assignment assignment) {
        cow.setPersistent(false);
        cow.setGlowing(true);
        cow.customName(this.messages.text("mission.rescue.cow"));
        Stray stray = new Stray(cow, assignment.player(), assignment.mission(), new AtomicBoolean());
        this.strays.put(cow.getUniqueId(), stray);
        this.scheduler.runOnTimer(cow, task -> check(stray), null, CHECK_TICKS, CHECK_TICKS);
    }

    /** On the cow's region. */
    private void check(Stray stray) {
        if (stray.arriving().get()) return;
        Player owner = Bukkit.getPlayer(stray.owner());
        if (owner == null
                || this.board.assignment(stray.owner(), stray.mission()).isEmpty()) {
            leave(stray.cow());
            return;
        }
        if (!this.air.isInside(stray.cow().getLocation())) return;
        stray.arriving().set(true);
        boolean counting = this.desk.count(owner, stray.mission(), saved -> {
            if (saved) this.scheduler.runOn(stray.cow(), () -> leave(stray.cow()), null);
            else stray.arriving().set(false);
        });
        if (!counting) stray.arriving().set(false);
    }

    /** It is picked up. The lead stays here. */
    private void leave(Cow cow) {
        World world = cow.getWorld();
        Location middle = cow.getLocation().add(0, cow.getHeight() / 2, 0);
        if (cow.isLeashed()) {
            cow.setLeashHolder(null);
            world.dropItemNaturally(middle, ItemStack.of(Material.LEAD));
        }
        world.spawnParticle(Particle.END_ROD, middle, 40, 0.5, 0.8, 0.5, 0.05);
        world.playSound(middle, Sound.ENTITY_ILLUSIONER_MIRROR_MOVE, SoundCategory.NEUTRAL, 1f, 1.2f);
        cow.remove();
    }
    // endregion

    // region Events
    /** Dead, picked up or unloaded. */
    @EventHandler
    public void onRemove(EntityRemoveEvent event) {
        this.strays.remove(event.getEntity().getUniqueId());
    }

    /** Nobody hits them by accident. */
    @EventHandler(ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent event) {
        if (event.getDamager() instanceof Player
                && this.strays.containsKey(event.getEntity().getUniqueId())) {
            event.setCancelled(true);
        }
    }

    /** New ones appear for the dead: they are no source of food and leather. */
    @EventHandler
    public void onDeath(EntityDeathEvent event) {
        if (!this.strays.containsKey(event.getEntity().getUniqueId())) return;
        event.getDrops().clear();
        event.setDroppedExp(0);
    }
    // endregion
}
