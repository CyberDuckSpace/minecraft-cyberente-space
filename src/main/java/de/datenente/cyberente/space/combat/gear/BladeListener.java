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
package de.datenente.cyberente.space.combat.gear;

import com.destroystokyo.paper.event.entity.EntityKnockbackByEntityEvent;
import de.datenente.cyberente.space.battery.DeviceKind;
import de.datenente.cyberente.space.battery.DevicePower;
import io.papermc.paper.event.entity.EntityKnockbackEvent;
import java.util.function.BooleanSupplier;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

/** The energy blade pushes away who it hits. */
final class BladeListener implements Listener {

    /** A normal hit; less of it arrives at who is hard to push. */
    static final double USUAL_PUSH = 0.4;

    /** Lasers and rockets come from farther away, whatever is in the hand (blocks, squared). */
    private static final double REACH_SQUARED = 7 * 7;

    /** Without its energy it is as good as a bare hand. */
    private static final double DAMAGE_WHEN_EMPTY = 1;

    private final double push;
    private final DevicePower battery;
    private final BooleanSupplier enabled;

    /**
     * @param push instead of {@link #USUAL_PUSH}
     * @param battery drained with each hit
     */
    BladeListener(double push, DevicePower battery, BooleanSupplier enabled) {
        this.push = push;
        this.battery = battery;
        this.enabled = enabled;
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent event) {
        if (event.getCause() != EntityDamageEvent.DamageCause.ENTITY_ATTACK || !this.enabled.getAsBoolean()) return;
        if (!(event.getDamager() instanceof Player player) || !isHit(player, event.getEntity())) return;
        ItemStack blade = player.getInventory().getItemInMainHand();
        if (!this.battery.check(player, blade, DeviceKind.ENERGY_BLADE)) {
            event.setDamage(Math.min(event.getDamage(), DAMAGE_WHEN_EMPTY));
        }
    }

    /** Nobody was against it. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onHitDone(EntityDamageByEntityEvent event) {
        if (event.getCause() != EntityDamageEvent.DamageCause.ENTITY_ATTACK || !this.enabled.getAsBoolean()) return;
        if (!(event.getDamager() instanceof Player player) || !isHit(player, event.getEntity())) return;
        ItemStack blade = player.getInventory().getItemInMainHand();
        if (!this.battery.works(player, blade, DeviceKind.ENERGY_BLADE)) return;
        this.battery.use(player, blade, DeviceKind.ENERGY_BLADE, 1);
        this.battery.show(player, blade, DeviceKind.ENERGY_BLADE);
    }

    /** With the blade in the hand, and close. */
    private static boolean isHit(Player player, Entity target) {
        return !player.isInsideVehicle()
                && CombatItem.BLADE.is(player.getInventory().getItemInMainHand())
                && player.getLocation().distanceSquared(target.getLocation()) <= REACH_SQUARED;
    }

    @EventHandler(ignoreCancelled = true)
    public void onPush(EntityKnockbackByEntityEvent event) {
        if (event.getCause() != EntityKnockbackEvent.Cause.ENTITY_ATTACK || !this.enabled.getAsBoolean()) return;
        LivingEntity target = event.getEntity();
        if (!(event.getHitBy() instanceof Player player) || !isHit(player, target)) return;
        ItemStack blade = player.getInventory().getItemInMainHand();
        if (!this.battery.works(player, blade, DeviceKind.ENERGY_BLADE)) return;
        double strength = this.push * Math.min(1, event.getKnockbackStrength() / USUAL_PUSH);
        event.setKnockback(stronger(target.getVelocity(), event.getKnockback(), strength));
    }

    /**
     * One hit can push several times, a sprint for example: so this is how fast the target is afterwards, not how much
     * faster it gets.
     *
     * @param velocity of the target before
     * @param knockback what is added to it
     * @param speed it flies away with at least
     */
    static Vector stronger(Vector velocity, Vector knockback, double speed) {
        Vector after = velocity.clone().add(knockback).setY(0);
        double present = after.length();
        if (present == 0 || present >= speed) return knockback;
        Vector missing = after.multiply(speed / present - 1);
        return knockback.clone().add(missing);
    }
}
