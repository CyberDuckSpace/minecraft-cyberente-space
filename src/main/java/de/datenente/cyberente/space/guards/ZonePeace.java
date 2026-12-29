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

import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import org.bukkit.block.Block;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;

/** Nobody but monsters is hurt in the zones, and no new monsters appear there: each with its own switch, whether a guard is out or not. */
public final class ZonePeace implements Listener {

    private final Predicate<Block> isProtected;
    private final BooleanSupplier isSafe;
    private final BooleanSupplier isGuarded;

    /**
     * @param isProtected from any thread
     * @param isSafe whether nobody is hurt
     * @param isGuarded whether no new monsters appear
     */
    public ZonePeace(Predicate<Block> isProtected, BooleanSupplier isSafe, BooleanSupplier isGuarded) {
        this.isProtected = isProtected;
        this.isSafe = isSafe;
        this.isGuarded = isGuarded;
    }

    /** Before others react to it. */
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        Entity victim = event.getEntity();
        if (this.isSafe.getAsBoolean()
                && isSheltered(victim)
                && !isFinal(event.getCause())
                && this.isProtected.test(victim.getLocation().getBlock())) {
            event.setCancelled(true);
        }
    }

    /** The hitboxes of vehicles do not live, their hits have to arrive. Armor stands are decoration, builders remove them. */
    static boolean isSheltered(Entity victim) {
        return victim instanceof LivingEntity && !(victim instanceof Enemy) && !(victim instanceof ArmorStand);
    }

    /** {@code /kill} still works, and nobody falls forever. */
    static boolean isFinal(DamageCause cause) {
        return cause == DamageCause.KILL || cause == DamageCause.SUICIDE || cause == DamageCause.VOID;
    }

    @EventHandler(ignoreCancelled = true)
    public void onSpawn(CreatureSpawnEvent event) {
        if (this.isGuarded.getAsBoolean()
                && Intruders.isUncalled(event.getEntity(), event.getSpawnReason())
                && this.isProtected.test(event.getLocation().getBlock())) {
            event.setCancelled(true);
        }
    }
}
