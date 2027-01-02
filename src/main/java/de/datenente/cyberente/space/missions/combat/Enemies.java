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
package de.datenente.cyberente.space.missions.combat;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.combat.HitRules;
import de.datenente.cyberente.space.guards.GuardModel;
import de.datenente.cyberente.space.life.LaserAttack;
import de.datenente.cyberente.space.missions.Assignment;
import de.datenente.cyberente.space.missions.MissionBoard;
import de.datenente.cyberente.space.moon.laser.LaserBolts;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityCombustEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityRemoveEvent;
import org.bukkit.event.entity.EntityTargetEvent;

/**
 * The mobs of missions. Each belongs to the stage of a player or a party and goes when nobody who works on it is near. They only fight players, change no
 * blocks, do not burn and leave nothing.
 */
public final class Enemies implements Listener {

    /** Tries to find natural ground for one, further away each time. */
    private static final int ATTEMPTS = 60;

    private static final int MIN_SPREAD = 4;
    private static final int ATTEMPTS_PER_BLOCK = 4;

    /** Further away from the players they go (blocks). */
    private static final double LEASH = 72;

    private static final long CHECK_TICKS = 40L;

    /**
     * @param owner for whom it appeared
     * @param stage see {@link Assignment#stageId}
     * @param onDefeat told how to say that the death is counted; until then the dead one still counts as present
     */
    private record Enemy(Mob mob, UUID owner, String stage, Consumer<Runnable> onDefeat) {}

    private final TaskScheduler scheduler;
    private final Messages messages;
    private final MissionBoard board;
    private final HitRules rules;
    private final LaserBolts bolts;
    private final BiConsumer<Mob, GuardModel> look;
    private final Map<UUID, Enemy> enemies = new ConcurrentHashMap<>();

    /**
     * @param rules what the lasers of some of them may do
     * @param look gives one the model of the resource pack
     */
    public Enemies(
            TaskScheduler scheduler,
            Messages messages,
            MissionBoard board,
            HitRules rules,
            LaserBolts bolts,
            BiConsumer<Mob, GuardModel> look) {
        this.scheduler = scheduler;
        this.messages = messages;
        this.board = board;
        this.rules = rules;
        this.bolts = bolts;
        this.look = look;
    }

    /** How many there are for a stage. From any thread. */
    public int present(Assignment assignment) {
        return (int) this.enemies.values().stream()
                .filter(enemy -> enemy.stage().equals(assignment.stageId()))
                .count();
    }

    // region Appearing
    /**
     * Lets some appear on natural ground around a place. On its region.
     *
     * @param onDefeat for each that dies; it has to run what it gets when that is counted
     * @return how many found a place
     */
    public int spawn(
            Player player,
            Assignment assignment,
            Squad squad,
            Location place,
            int wanted,
            Consumer<Runnable> onDefeat) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        int found = 0;
        for (int attempt = 0; attempt < ATTEMPTS && found < wanted; attempt++) {
            int spread = MIN_SPREAD + attempt / ATTEMPTS_PER_BLOCK;
            int x = place.getBlockX() + random.nextInt(-spread, spread + 1);
            int z = place.getBlockZ() + random.nextInt(-spread, spread + 1);
            Location ground = squad.planet().ground(place.getWorld(), x, z).orElse(null);
            if (ground == null) continue;
            Squad.Member<?> member = squad.member(found);
            Mob mob = spawn(squad, member, ground);
            // Another plugin or a peaceful world does not want it
            if (!mob.isValid()) return found;
            if (squad.laser() > 0) LaserAttack.teach(mob, squad.laser(), this.rules, this.bolts);
            if (member.model() != null) this.look.accept(mob, member.model());
            this.enemies.put(mob.getUniqueId(), new Enemy(mob, assignment.player(), assignment.stageId(), onDefeat));
            if (Bukkit.isOwnedByCurrentRegion(player)) mob.setTarget(player);
            this.scheduler.runOnTimer(mob, task -> check(mob), null, CHECK_TICKS, CHECK_TICKS);
            found++;
        }
        return found;
    }

    private <T extends Mob> Mob spawn(Squad squad, Squad.Member<T> member, Location ground) {
        return ground.getWorld().spawn(ground, member.type(), false, mob -> {
            mob.setPersistent(false);
            mob.setRemoveWhenFarAway(true);
            mob.setCanPickupItems(false);
            mob.customName(this.messages.text(squad.nameKey()));
            mob.setCustomNameVisible(true);
            member.dress().accept(mob);
        });
    }
    // endregion

    // region Leaving
    /** On the mob's region. */
    private void check(Mob mob) {
        Enemy enemy = this.enemies.get(mob.getUniqueId());
        if (enemy == null || mob.isDead()) return;
        boolean isWanted = this.board.workers(enemy.owner(), enemy.stage()).stream()
                .map(Bukkit::getPlayer)
                .anyMatch(player -> player != null && isNear(player, mob));
        if (isWanted) return;
        mob.getWorld()
                .spawnParticle(
                        Particle.POOF, mob.getLocation().add(0, mob.getHeight() / 2, 0), 15, 0.3, 0.6, 0.3, 0.02);
        mob.remove();
    }

    /** On Folia a player in another region is far away. */
    private static boolean isNear(Player player, Mob mob) {
        return Bukkit.isOwnedByCurrentRegion(player)
                && player.getWorld().equals(mob.getWorld())
                && !player.isDead()
                && player.getLocation().distanceSquared(mob.getLocation()) <= LEASH * LEASH;
    }

    /** Away, unloaded or gone in a peaceful world. The dead stay here until they are counted. */
    @EventHandler
    public void onRemove(EntityRemoveEvent event) {
        if (event.getCause() != EntityRemoveEvent.Cause.DEATH) {
            this.enemies.remove(event.getEntity().getUniqueId());
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDeath(EntityDeathEvent event) {
        UUID id = event.getEntity().getUniqueId();
        Enemy enemy = this.enemies.get(id);
        if (enemy == null) return;
        event.getDrops().clear();
        enemy.onDefeat().accept(() -> this.enemies.remove(id));
    }
    // endregion

    // region Manners
    @EventHandler(ignoreCancelled = true)
    public void onTarget(EntityTargetEvent event) {
        if (event.getTarget() != null
                && !(event.getTarget() instanceof Player)
                && this.enemies.containsKey(event.getEntity().getUniqueId())) {
            event.setCancelled(true);
        }
    }

    /** Neither the sun nor lava: their bodies would light other things. */
    @EventHandler(ignoreCancelled = true)
    public void onBurn(EntityCombustEvent event) {
        if (this.enemies.containsKey(event.getEntity().getUniqueId())) event.setCancelled(true);
    }
    // endregion
}
