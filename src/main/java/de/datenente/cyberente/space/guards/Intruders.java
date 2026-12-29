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

import java.util.List;
import java.util.Set;
import org.bukkit.entity.Boss;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.entity.Tameable;
import org.bukkit.entity.Warden;
import org.bukkit.event.entity.CreatureSpawnEvent.SpawnReason;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/** Whom the guards shoot, and what is left of them. */
final class Intruders {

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

    private Intruders() {}

    /**
     * Monsters that belong to nobody. The opponents of missions have a name. On the region of the entity.
     */
    static boolean isIntruder(Entity entity) {
        return entity instanceof Enemy
                && entity instanceof Mob mob
                && !mob.isDead()
                && !mob.isInvulnerable()
                && !isKept(mob)
                && !isTooStrong(mob);
    }

    /** Somebody wants it here. One in a gravity laser does not think for itself, like those that others make stand still. */
    private static boolean isKept(Mob mob) {
        return mob.customName() != null
                || mob.isLeashed()
                || mob instanceof Tameable pet && pet.isTamed()
                || !mob.hasAI()
                || !mob.isAware();
    }

    /** They come only when somebody calls them, and the gravity laser does not take them either. */
    private static boolean isTooStrong(Mob mob) {
        return mob instanceof Boss || mob instanceof Warden;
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

    /** Only what it has picked up stays: that can belong to a player. */
    static void clear(List<ItemStack> drops, List<ItemStack> pickedUp) {
        drops.removeIf(drop -> !pickedUp.contains(drop));
    }
}
