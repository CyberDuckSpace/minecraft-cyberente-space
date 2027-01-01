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
package de.datenente.cyberente.space.life;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskHandle;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.combat.HitRules;
import de.datenente.cyberente.space.missions.Planet;
import de.datenente.cyberente.space.moon.laser.LaserBolts;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.block.data.BlockData;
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
 * The hostile mobs of Mars, a few of them also on the moon, while they live. They are not saved, hunt only players, change no blocks and go when nobody is
 * near or the switch is off. Those of missions are not among them.
 */
final class RoamingMonsters implements Listener {

    /** Without a player this close they go (blocks). */
    private static final double LEASH = 80;

    private static final long LOOK_TICKS = 20L;

    /** Dust runners raise dust this often. */
    private static final long DUST_TICKS = 4L;

    private final TaskScheduler scheduler;
    private final Messages messages;
    private final LifeConfig config;
    private final LootLimit loot;
    private final Prey prey;
    private final HitRules rules;
    private final LaserBolts bolts;
    private final Predicate<World> enabled;

    /** The world of each one. */
    private final Map<UUID, UUID> alive = new ConcurrentHashMap<>();

    private final BlockData dust = Material.RED_SAND.createBlockData();

    RoamingMonsters(
            TaskScheduler scheduler,
            Messages messages,
            LifeConfig config,
            LootLimit loot,
            Prey prey,
            HitRules rules,
            LaserBolts bolts,
            Predicate<World> enabled) {
        this.scheduler = scheduler;
        this.messages = messages;
        this.config = config;
        this.loot = loot;
        this.prey = prey;
        this.rules = rules;
        this.bolts = bolts;
        this.enabled = enabled;
    }

    /** From any thread. */
    long count(World world) {
        return this.alive.values().stream().filter(world.getUID()::equals).count();
    }

    /** Whoever is called to another world is as strong as on Mars. */
    private LifeConfig.Strength strength(MonsterKind kind, World world) {
        Planet planet = Planet.of(world).orElse(Planet.MARS);
        return this.config
                .kinds()
                .get(kind)
                .percent(this.config.monsters().get(planet).strength());
    }

    // region Appearing
    /** On the region of the place. Another plugin or a peaceful world can be against it: then it is not valid. */
    Mob spawn(MonsterKind kind, Location place) {
        LifeConfig.Strength strength = strength(kind, place.getWorld());
        Mob spawned = place.getWorld().spawn(place, kind.type(), false, mob -> {
            PlanetMonsters.mark(mob, kind);
            mob.setPersistent(false);
            mob.setRemoveWhenFarAway(true);
            mob.setCanPickupItems(false);
            mob.customName(this.messages.text(kind.nameKey()));
            mob.setCustomNameVisible(kind == MonsterKind.RAIDER_LEADER);
            kind.prepare(mob, strength);
        });
        if (!spawned.isValid()) return spawned;
        this.alive.put(spawned.getUniqueId(), place.getWorld().getUID());
        if (kind.isShooter()) {
            LaserAttack.teach(spawned, strength.damage(), this.rules, this.bolts);
        }
        this.scheduler.runOnTimer(spawned, task -> look(task, spawned), null, 1L, LOOK_TICKS);
        if (kind == MonsterKind.DUST_RUNNER) {
            this.scheduler.runOnTimer(spawned, task -> raiseDust(spawned), null, 1L, DUST_TICKS);
        }
        return spawned;
    }
    // endregion

    // region Living
    /** On the region of the mob. */
    private void look(TaskHandle task, Mob mob) {
        if (mob.isDead()) return;
        if (!this.enabled.test(mob.getWorld()) || !Prey.isAnybodyNear(mob, LEASH)) {
            task.cancel();
            vanish(mob);
            return;
        }
        Player target = this.prey.find(mob).orElse(null);
        // The game only lets spiders hunt in the dark
        if (mob.getTarget() != target) mob.setTarget(target);
    }

    private static void vanish(Mob mob) {
        Location middle = mob.getLocation().add(0, mob.getHeight() / 2, 0);
        mob.getWorld().spawnParticle(Particle.POOF, middle, 15, 0.3, 0.6, 0.3, 0.02);
        mob.remove();
    }

    private void raiseDust(Mob mob) {
        if (!mob.isOnGround() || mob.getTarget() == null) return;
        mob.getWorld().spawnParticle(Particle.BLOCK, mob.getLocation(), 4, 0.3, 0.1, 0.3, 0, this.dust);
    }

    @EventHandler
    public void onRemove(EntityRemoveEvent event) {
        this.alive.remove(event.getEntity().getUniqueId());
    }

    @EventHandler(ignoreCancelled = true)
    public void onTarget(EntityTargetEvent event) {
        if (event.getTarget() == null || !PlanetMonsters.isOne(event.getEntity())) return;
        boolean isPrey = event.getTarget() instanceof Player player
                && event.getEntity() instanceof Mob mob
                && this.prey.isPrey(mob, player, Prey.REACH);
        if (!isPrey) event.setCancelled(true);
    }

    /** Neither the sun nor lava: their bodies would light other things. */
    @EventHandler(ignoreCancelled = true)
    public void onBurn(EntityCombustEvent event) {
        if (PlanetMonsters.isOne(event.getEntity())) event.setCancelled(true);
    }
    // endregion

    /** Before the listeners of others, such as the guards, who can still take the loot away. */
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onDeath(EntityDeathEvent event) {
        MonsterKind kind = PlanetMonsters.kindOf(event.getEntity()).orElse(null);
        if (kind == null) return;
        event.getDrops().clear();
        Player killer = event.getEntity().getKiller();
        if (killer == null || !this.loot.take(killer.getUniqueId())) {
            event.setDroppedExp(0);
            return;
        }
        Loot.drop(this.config.kinds().get(kind).loot(), event);
    }
}
