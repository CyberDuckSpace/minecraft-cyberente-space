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
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.menu.Menu;
import de.datenente.cyberente.menu.MenuEntry;
import de.datenente.cyberente.menu.MenuIcon;
import de.datenente.cyberente.menu.Menus;
import de.datenente.cyberente.space.TestMessages;
import de.datenente.cyberente.space.vehicles.controls.ControlMenu;
import de.datenente.cyberente.space.vehicles.controls.ControlStyle;
import de.datenente.cyberente.space.vehicles.controls.VehicleAction;
import de.datenente.cyberente.space.vehicles.controls.VehicleTool;
import de.datenente.cyberente.space.vehicles.horn.HornMenu;
import java.util.List;
import java.util.Optional;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class OnboardMenuTest {

    private final Menus menus = mock(Menus.class);
    private final Vehicles vehicles = mock(Vehicles.class);
    private final TravelMenu travel = mock(TravelMenu.class);
    private final HornMenu horns = mock(HornMenu.class);
    private final Vehicle vehicle = mock(Vehicle.class);
    private final VehicleTools tools = mock(VehicleTools.class);
    private final Player driver = mock(Player.class);
    private final Player passenger = mock(Player.class);
    private final OnboardMenu menu = new OnboardMenu(
            this.menus,
            TestMessages.bundled(),
            this.vehicles,
            this.travel,
            this.horns,
            mock(ControlMenu.class),
            mock(ControlStyle.class));

    @BeforeEach
    void drives() {
        when(this.vehicles.drivenBy(this.driver)).thenReturn(Optional.of(this.vehicle));
        when(this.vehicle.tools()).thenReturn(this.tools);
        when(this.vehicle.canUse(any())).thenReturn(true);
        when(this.vehicle.riders()).thenReturn(List.of(this.driver));
        when(this.vehicle.hold()).thenReturn(Optional.empty());
        when(this.tools.listed(anyBoolean())).thenReturn(List.of());
        when(this.passenger.getName()).thenReturn("Ada");
    }

    private Menu shown() {
        ArgumentCaptor<Menu> menu = ArgumentCaptor.forClass(Menu.class);
        verify(this.menus, atLeastOnce()).show(eq(this.driver), menu.capture());
        return menu.getValue();
    }

    private List<String> labels() {
        return shown().buttons().stream()
                .map(button -> TestMessages.plain(button.label()))
                .toList();
    }

    private void click(String label) {
        MenuEntry button = shown().buttons().stream()
                .filter(each -> TestMessages.plain(each.label()).equals(label))
                .findFirst()
                .orElseThrow();
        button.onClick().accept(this.driver, null);
    }

    @Test
    void aPlainCarHasOnlyTwoButtons() {
        this.menu.aboard(this.driver);
        assertEquals(List.of("Einpacken", "Einstellen"), labels());
    }

    @Test
    void theWayAndPassengersAreThereIfThereAreAny() {
        when(this.travel.hasChoice(this.driver)).thenReturn(true);
        when(this.travel.icon(any())).thenReturn(MenuIcon.of(Material.COMPASS));
        when(this.travel.goal(this.driver)).thenReturn(Optional.empty());
        when(this.vehicle.riders()).thenReturn(List.of(this.driver, this.passenger));
        this.menu.aboard(this.driver);
        assertEquals(List.of("Reiseziel", "Mitfahrer (1)", "Einpacken", "Einstellen"), labels());
        click("Mitfahrer (1)");
        click("Ada aussteigen lassen");
        verify(this.passenger).leaveVehicle();
    }

    @Test
    void onATripItCanOnlyBeCalledOff() {
        when(this.vehicle.canUse(any())).thenReturn(false);
        when(this.tools.find("fly")).thenReturn(Optional.of(VehicleTool.of(VehicleAction.FLY, player -> {})));
        this.menu.aboard(this.driver);
        assertEquals(List.of("Reiseziel"), labels());
    }

    /** A menu can stay open while the driver gets out. */
    @Test
    void anOldMenuDoesNothing() {
        this.menu.aboard(this.driver);
        click("Einpacken");
        verify(this.vehicle).pack(this.driver);
        when(this.vehicles.drivenBy(this.driver)).thenReturn(Optional.empty());
        Vehicle gone = mock(Vehicle.class);
        when(this.vehicles.drivenBy(this.driver)).thenReturn(Optional.of(gone));
        click("Einpacken");
        verify(this.vehicle).pack(this.driver);
        verify(gone, never()).pack(any());
    }

    @Test
    void fromOutsideThereIsTheHoldAndPacking() {
        this.menu.outside(this.driver, this.vehicle);
        assertEquals(List.of("Einpacken"), labels());
        when(this.vehicle.hold()).thenReturn(Optional.of(player -> {}));
        this.menu.outside(this.driver, this.vehicle);
        assertEquals(List.of("Laderaum", "Einpacken"), labels());
        // The vehicle has become an item in the meantime
        when(this.vehicle.isRemoved()).thenReturn(true);
        click("Einpacken");
        verify(this.vehicle, never()).pack(any());
        assertTrue(this.vehicle.isRemoved());
    }
}
