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
package de.datenente.cyberente.space.vehicles.car;

import de.datenente.cyberente.space.combat.gear.CombatConfig;
import java.util.EnumSet;
import java.util.Set;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;

/** The armoured car keeps a part of the damage away from everybody who sits in it. */
public final class ArmorListener implements Listener {

    /** Comes from inside or from the game itself: no armor helps. */
    private static final Set<DamageCause> INSIDE = EnumSet.of(
            DamageCause.VOID,
            DamageCause.KILL,
            DamageCause.SUICIDE,
            DamageCause.WORLD_BORDER,
            DamageCause.STARVATION,
            DamageCause.DROWNING,
            DamageCause.POISON,
            DamageCause.WITHER);

    private final CarFleet fleet;
    private final CombatConfig.ArmoredCar values;

    public ArmorListener(CarFleet fleet, CombatConfig.ArmoredCar values) {
        this.fleet = fleet;
        this.values = values;
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player) || !isStopped(event.getCause())) return;
        Entity seat = player.getVehicle();
        if (seat == null) return;
        Car car = this.fleet.of(seat);
        if (car != null && car.data().model().isArmored()) event.setDamage(this.values.reduce(event.getDamage()));
    }

    static boolean isStopped(DamageCause cause) {
        return !INSIDE.contains(cause);
    }
}
