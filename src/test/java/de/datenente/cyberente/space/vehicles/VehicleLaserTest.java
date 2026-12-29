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

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.combat.HitRules;
import java.util.List;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

class VehicleLaserTest {

    @Test
    void onlyTheFighterIsStrong() {
        for (VehicleLaser.Strength weak : List.of(VehicleLaser.RESCUE, VehicleLaser.FREIGHTER)) {
            assertTrue(weak.damage() < VehicleLaser.FIGHTER.damage());
            assertTrue(weak.pause() > VehicleLaser.FIGHTER.pause());
            assertTrue(weak.reach() < VehicleLaser.FIGHTER.reach());
        }
    }

    @Test
    void theTurretIsWeakerThanTheFighterToo() {
        VehicleLaser.Strength turret = VehicleLaser.Strength.ofTurret(5, new Vector(0, 2, 1));
        assertTrue(turret.pause() > VehicleLaser.FIGHTER.pause());
        assertTrue(turret.reach() < VehicleLaser.FIGHTER.reach());
    }

    @Test
    void theseShipsHaveALaser() {
        for (ShipKind kind : List.of(ShipKind.RESCUE, ShipKind.FREIGHTER, ShipKind.FIGHTER, ShipKind.COMBAT_PLANE)) {
            assertTrue(hasLaser(kind), kind.id());
        }
        for (ShipKind kind : List.of(ShipKind.SCOUT, ShipKind.TRAVEL_PLANE, ShipKind.CARGO_PLANE)) {
            assertFalse(hasLaser(kind), kind.id());
        }
    }

    /** Like the rockets: a cross each time, the text only now and then, and nothing comes out. */
    @Test
    void itDoesNotShootInProtectedZones() {
        Ship ship = mock(Ship.class, RETURNS_DEEP_STUBS);
        GunSight sight = mock();
        HitRules hits = mock();
        Messages messages = mock();
        Player pilot = mock();
        when(ship.guns().hits()).thenReturn(hits);
        when(ship.guns().messages()).thenReturn(messages);
        when(hits.isProtected(any())).thenReturn(true);
        VehicleTool tool = new VehicleLaser(ship, sight, VehicleLaser.FIGHTER).tool();
        try (MockedStatic<EmptyShot> shots = mockStatic(EmptyShot.class)) {
            for (int tick : new int[] {0, 1, ShotRefusal.PAUSE, ShotRefusal.TELL_PAUSE}) {
                when(ship.ticks()).thenReturn(tick);
                tool.click().accept(pilot);
            }
            shots.verify(() -> EmptyShot.show(eq(pilot), any()), times(3));
        }
        verify(messages, times(2)).send(pilot, "vehicle.laser.protected");
        verifyNoInteractions(sight);
    }

    private static boolean hasLaser(ShipKind kind) {
        return kind.ability(mock(Ship.class, RETURNS_DEEP_STUBS)).tools().stream()
                .anyMatch(tool -> tool.action() == VehicleAction.LASER);
    }
}
