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
package de.datenente.cyberente.space.vehicles;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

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

/** The same rules as in the add-ons for Java and Bedrock. */
class CarRamTest {

    @Test
    void slowCarsHurtNobodyFastOnesKillAZombie() {
        assertEquals(0, RamDamage.ofImpact(0.19));
        assertEquals(0, RamDamage.ofImpact(-0.75));
        assertTrue(RamDamage.MIN_SPEED * Car.BLOCKS_PER_TICK_TO_KMH > 14);
        assertTrue(RamDamage.ofImpact(0.2) > 0);
        assertEquals(12, RamDamage.ofImpact(0.375), 1e-6);
        assertEquals(24, RamDamage.ofImpact(0.75), 1e-6);
        assertEquals(24, RamDamage.ofImpact(2), 1e-6);
    }

    @Test
    void petsVillagersPlayersAndSeatsAreSafe() {
        assertTrue(CarRam.isTarget(mock(Zombie.class)));
        assertTrue(CarRam.isTarget(mock(Pig.class)));
        assertTrue(CarRam.isTarget(mock(Wolf.class)));

        Wolf pet = mock(Wolf.class);
        when(pet.isTamed()).thenReturn(true);
        assertFalse(CarRam.isTarget(pet));
        assertFalse(CarRam.isTarget(mock(Villager.class)));
        assertFalse(CarRam.isTarget(mock(Player.class)));
        Mob seat = mock(Pig.class);
        when(seat.isInvulnerable()).thenReturn(true);
        assertFalse(CarRam.isTarget(seat));
    }

    @Test
    void itHitsInFrontOfTheCar() {
        BoundingBox area = CarRam.bumper(new Location(null, 10, 64, 10), new Vector(0, 0, 1));
        assertTrue(area.contains(10, 65, 12));
        assertFalse(area.contains(10, 65, 9.5));
        assertFalse(area.contains(10, 66, 12));
    }

    @Test
    void theRamIsInUntilItStrikes() {
        CarRam ram = new CarRam();
        ram.tick();
        assertEquals(0, ram.extension());
    }
}
