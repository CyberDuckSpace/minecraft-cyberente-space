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
package de.datenente.cyberente.space.vehicles.weapons;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.combat.Rockets;
import de.datenente.cyberente.space.vehicles.controls.VehicleTool;
import de.datenente.cyberente.space.vehicles.ship.Ship;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

class RocketLauncherTest {

    private final Ship ship = mock(Ship.class, RETURNS_DEEP_STUBS);
    private final Rockets rockets = mock();
    private final Messages messages = mock();
    private final Player pilot = mock();

    /** Without a rocket: a cross each time, the text only now and then, and the next try soon. */
    @Test
    void aRefusedRocketShowsACross() {
        GunSight sight = mock();
        when(sight.look(any(), anyDouble())).thenReturn(new GunSight.Aim(new Vector(), null));
        when(this.ship.place()).thenAnswer(call -> new Location(null, 0, 0, 0));
        when(this.ship.guns().rockets()).thenReturn(this.rockets);
        when(this.ship.guns().messages()).thenReturn(this.messages);
        when(this.rockets.launch(any(), any(), any(), any())).thenReturn(Rockets.Launch.NO_AMMUNITION);
        VehicleTool tool = new RocketLauncher(this.ship, sight, RocketLauncher.WINGS).tool();
        try (MockedStatic<EmptyShot> shots = mockStatic(EmptyShot.class)) {
            for (int tick : new int[] {0, 1, ShotRefusal.PAUSE, ShotRefusal.TELL_PAUSE}) {
                when(this.ship.ticks()).thenReturn(tick);
                tool.click().accept(this.pilot);
            }
            shots.verify(() -> EmptyShot.show(eq(this.pilot), any()), times(3));
        }
        verify(this.messages, times(2)).send(this.pilot, "rocket.no-ammunition");
    }
}
