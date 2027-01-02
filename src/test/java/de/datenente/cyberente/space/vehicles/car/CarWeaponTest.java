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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.space.vehicles.model.BitePose;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Location;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Pig;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.entity.Wolf;
import org.bukkit.entity.Zombie;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.Test;

/** The same rules as in the addons for Java and Bedrock. */
class CarWeaponTest {

    @Test
    void slowCarsHurtNobodyFastOnesKillAZombie() {
        assertEquals(0, MobDamage.ofImpact(0.19));
        assertEquals(0, MobDamage.ofImpact(-0.75));
        assertTrue(MobDamage.MIN_SPEED * Car.BLOCKS_PER_TICK_TO_KMH > 14);
        assertTrue(MobDamage.ofImpact(0.2) > 0);
        assertEquals(12, MobDamage.ofImpact(0.375), 1e-6);
        assertEquals(24, MobDamage.ofImpact(0.75), 1e-6);
        assertEquals(24, MobDamage.ofImpact(2), 1e-6);
    }

    @Test
    void petsVillagersPlayersAndSeatsAreSafe() {
        assertTrue(CarWeapon.isTarget(mock(Zombie.class)));
        assertTrue(CarWeapon.isTarget(mock(Pig.class)));
        assertTrue(CarWeapon.isTarget(mock(Wolf.class)));

        Wolf pet = mock(Wolf.class);
        when(pet.isTamed()).thenReturn(true);
        assertFalse(CarWeapon.isTarget(pet));
        assertFalse(CarWeapon.isTarget(mock(Villager.class)));
        assertFalse(CarWeapon.isTarget(mock(Player.class)));
        Mob seat = mock(Pig.class);
        when(seat.isInvulnerable()).thenReturn(true);
        assertFalse(CarWeapon.isTarget(seat));
    }

    @Test
    void itHitsInFrontOfTheCar() {
        BoundingBox area = CarWeapon.bumper(new Location(null, 10, 64, 10), new Vector(0, 0, 1));
        assertTrue(area.contains(10, 65, 12));
        assertFalse(area.contains(10, 65, 9.5));
        assertFalse(area.contains(10, 66, 12));
    }

    @Test
    void theMouthIsShutUntilItBites() {
        CarWeapon weapon = new CarWeapon();
        assertEquals(BitePose.REST, weapon.pose(1));
        assertFalse(weapon.snaps(1));
    }

    @Test
    void itBitesOnceASecondWhenTheMouthSnapsShut() {
        CarWeapon weapon = new CarWeapon();
        List<Integer> bites = new ArrayList<>();
        // The space bar is held all the time
        for (int tick = 1; tick <= 60; tick++) {
            if (weapon.snaps(tick)) bites.add(tick);
            weapon.open(tick);
        }
        assertEquals(List.of(6, 26, 46), bites);
    }
}
