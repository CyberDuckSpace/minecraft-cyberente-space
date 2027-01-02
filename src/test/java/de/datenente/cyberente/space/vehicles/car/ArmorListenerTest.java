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

import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.space.combat.gear.CombatConfig;
import de.datenente.cyberente.space.vehicles.model.CarModelsTest;
import org.bukkit.entity.Pig;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.junit.jupiter.api.Test;

class ArmorListenerTest {

    private final CarFleet fleet = mock();
    private final Car car = mock(Car.class, RETURNS_DEEP_STUBS);
    private final Pig seat = mock();
    private final Player player = mock();
    private final ArmorListener listener = new ArmorListener(this.fleet, new CombatConfig.ArmoredCar(50, 5, 5));

    private EntityDamageEvent hurt(DamageCause cause, String model) {
        when(this.fleet.of(this.seat)).thenReturn(this.car);
        when(this.car.data().model()).thenReturn(CarModelsTest.MODELS.orDefault(model));
        EntityDamageEvent event = mock();
        when(event.getEntity()).thenReturn(this.player);
        when(event.getCause()).thenReturn(cause);
        when(event.getDamage()).thenReturn(8.0);
        this.listener.onDamage(event);
        return event;
    }

    @Test
    void halfOfAHitArrives() {
        when(this.player.getVehicle()).thenReturn(this.seat);
        verify(hurt(DamageCause.ENTITY_ATTACK, "armored")).setDamage(4.0);
    }

    @Test
    void otherCarsAndHungerAreAsAlways() {
        when(this.player.getVehicle()).thenReturn(this.seat);
        verify(hurt(DamageCause.ENTITY_ATTACK, "battle"), never()).setDamage(anyDouble());
        verify(hurt(DamageCause.STARVATION, "armored"), never()).setDamage(anyDouble());
    }

    @Test
    void whoStandsNextToItIsNotProtected() {
        verify(hurt(DamageCause.ENTITY_ATTACK, "armored"), never()).setDamage(anyDouble());
    }
}
