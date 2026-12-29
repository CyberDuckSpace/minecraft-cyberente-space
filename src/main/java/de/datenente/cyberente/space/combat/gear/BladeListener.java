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
import io.papermc.paper.event.entity.EntityKnockbackEvent;
import java.util.function.BooleanSupplier;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.util.Vector;

/** The energy blade pushes away who it hits. */
final class BladeListener implements Listener {

    /** A normal hit; less of it arrives at who is hard to push. */
    static final double USUAL_PUSH = 0.4;

    /** Lasers and rockets come from farther away, whatever is in the hand (blocks, squared). */
    private static final double REACH_SQUARED = 7 * 7;

    private final double push;
    private final BooleanSupplier enabled;

    /** @param push instead of {@link #USUAL_PUSH} */
    BladeListener(double push, BooleanSupplier enabled) {
        this.push = push;
        this.enabled = enabled;
    }

    @EventHandler(ignoreCancelled = true)
    public void onPush(EntityKnockbackByEntityEvent event) {
        if (event.getCause() != EntityKnockbackEvent.Cause.ENTITY_ATTACK || !this.enabled.getAsBoolean()) return;
        LivingEntity target = event.getEntity();
        if (!(event.getHitBy() instanceof Player player) || player.isInsideVehicle()) return;
        if (!CombatItem.BLADE.is(player.getInventory().getItemInMainHand())) return;
        if (player.getLocation().distanceSquared(target.getLocation()) > REACH_SQUARED) return;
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
