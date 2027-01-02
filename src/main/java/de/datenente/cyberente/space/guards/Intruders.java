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
package de.datenente.cyberente.space.guards;

import de.datenente.cyberente.space.life.PlanetMonsters;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import org.bukkit.entity.EnderDragon;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.entity.Tameable;
import org.bukkit.event.entity.CreatureSpawnEvent.SpawnReason;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/** Whom the guards shoot, and what is left of them. */
public final class Intruders {

    /** Nobody wanted these monsters. Missions, commands, eggs and other plugins have reasons of their own. */
    private static final Set<SpawnReason> UNCALLED = Set.of(
            SpawnReason.NATURAL,
            SpawnReason.CHUNK_GEN,
            SpawnReason.JOCKEY,
            SpawnReason.MOUNT,
            SpawnReason.PATROL,
            SpawnReason.RAID,
            SpawnReason.REINFORCEMENTS,
            SpawnReason.SILVERFISH_BLOCK,
            SpawnReason.SPAWNER,
            SpawnReason.TRAP,
            SpawnReason.TRIAL_SPAWNER,
            SpawnReason.VILLAGE_INVASION);

    /** Drop chance of what a monster has picked up. */
    private static final float SURE = 1;

    private Intruders() {}

    /**
     * Monsters that belong to nobody. The opponents of missions have a name, and the dragon belongs to the End. On the region of the entity.
     */
    public static boolean isIntruder(Entity entity) {
        return entity instanceof Enemy
                && entity instanceof Mob mob
                && !mob.isDead()
                && !mob.isInvulnerable()
                && !isKept(mob)
                && !(mob instanceof EnderDragon);
    }

    /** Somebody wants it here: they gave it a name, only the monsters of the planets come with one. One in a gravity laser does not think for itself, like those that others make stand still. */
    private static boolean isKept(Mob mob) {
        return mob.customName() != null && !PlanetMonsters.isOne(mob)
                || mob.isLeashed()
                || mob instanceof Tameable pet && pet.isTamed()
                || !mob.hasAI()
                || !mob.isAware();
    }

    /** Whether it would appear in the zone by itself. */
    static boolean isUncalled(Entity entity, SpawnReason reason) {
        return entity instanceof Enemy && UNCALLED.contains(reason);
    }

    /**
     * Whether a dead monster leaves nothing behind.
     *
     * @param killer who did it
     * @param byGuard whether that is a guard
     * @param wasShot whether a guard has hit it before
     */
    static boolean isWorthless(@Nullable Entity killer, boolean byGuard, boolean wasShot) {
        return byGuard || wasShot && !(killer instanceof Player);
    }

    /** For those who were not killed by a player. What they have picked up can belong to one and stays. */
    public static void leaveNothing(EntityDeathEvent event) {
        clear(event.getDrops(), pickedUp(event.getEntity()));
        event.setDroppedExp(0);
    }

    private static List<ItemStack> pickedUp(LivingEntity dead) {
        if (!(dead instanceof Mob mob)) return List.of();
        return Arrays.stream(EquipmentSlot.values())
                .filter(mob::canUseEquipmentSlot)
                .filter(slot -> mob.getEquipment().getDropChance(slot) >= SURE)
                .map(mob.getEquipment()::getItem)
                .filter(item -> !item.isEmpty())
                .toList();
    }

    /** Only what it has picked up stays: that can belong to a player. */
    static void clear(List<ItemStack> drops, List<ItemStack> pickedUp) {
        drops.removeIf(drop -> !pickedUp.contains(drop));
    }
}
