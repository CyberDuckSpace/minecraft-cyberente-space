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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.withSettings;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.platform.ServerPlatform;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.vehicles.controls.VehicleInput;
import java.util.function.BooleanSupplier;
import org.bukkit.entity.Player;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class DriverListenerTest {

    private final Player driver = mock(Player.class);
    private final VehicleTools tools = mock(VehicleTools.class);
    private final TaskScheduler scheduler = mock(TaskScheduler.class);
    private final Fleet<?> fleet = mock(
            Fleet.class,
            withSettings()
                    .useConstructor(
                            mock(ServerPlatform.class),
                            this.scheduler,
                            mock(Messages.class),
                            mock(ParkingSpace.class),
                            (BooleanSupplier) () -> true,
                            null,
                            mock(VehicleServices.class)));

    private PlayerInteractEvent rightClick(boolean belongsToVehicle) {
        Vehicle vehicle = mock(Vehicle.class);
        when(vehicle.tools()).thenReturn(this.tools);
        when(this.fleet.drivenBy(this.driver)).thenAnswer(call -> vehicle);
        when(this.tools.press(this.driver, VehicleInput.RIGHT_CLICK)).thenReturn(belongsToVehicle);
        PlayerInteractEvent event = mock(PlayerInteractEvent.class);
        when(event.getAction()).thenReturn(Action.RIGHT_CLICK_AIR);
        when(event.getPlayer()).thenReturn(this.driver);
        new DriverListener(this.fleet).onUse(event);
        return event;
    }

    /** The server answers a cancelled click with the real item, which would cover the picture. */
    @Test
    void thePicturesComeBackRightAfterAClick() {
        verify(rightClick(true)).setCancelled(true);
        ArgumentCaptor<Runnable> later = ArgumentCaptor.forClass(Runnable.class);
        verify(this.scheduler).runOnLater(eq(this.driver), later.capture(), any(), eq(1L));
        later.getValue().run();
        verify(this.tools).refresh();
    }

    @Test
    void theOwnItemIsUsedAsAlways() {
        verify(rightClick(false), never()).setCancelled(true);
        verify(this.scheduler, never()).runOnLater(any(), any(), any(), anyLong());
    }
}
