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
package de.datenente.cyberente.space.town.cable;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.town.TownFixtures;
import de.datenente.cyberente.space.town.TownLayout;
import de.datenente.cyberente.space.town.TownPlace;
import de.datenente.cyberente.space.worlds.TickingPlace;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.plugin.java.JavaPlugin;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

class GondolaTest {

    private final UUID id = UUID.randomUUID();
    private final World world = mock();
    private final CableCars cars = mock();
    private final TaskScheduler scheduler = mock();
    private final Gondola gondola =
            new Gondola(this.cars, new TownPlace(this.id, new BlockPos(0, 60, 0), mock(TownLayout.class)));

    /** Its riders are only found as long as the gondola knows the seats they fall out of. */
    @Test
    void comesAgainOnlyWhenTheOldSeatsAreGone() {
        when(this.cars.services())
                .thenReturn(new CableCars.Services(
                        true,
                        mock(JavaPlugin.class),
                        this.scheduler,
                        mock(Messages.class),
                        mock(TownFixtures.class),
                        player -> false,
                        player -> false,
                        () -> true));
        when(this.cars.isOpen(this.gondola)).thenReturn(true);
        when(this.world.isChunkLoaded(any(Integer.class), any(Integer.class))).thenReturn(true);
        doAnswer(call -> {
                    call.<Runnable>getArgument(1).run();
                    return null;
                })
                .when(this.scheduler)
                .runAt(any(Location.class), any(Runnable.class));
        GondolaBody old = mock();
        when(this.cars.build(any())).thenReturn(old, mock(GondolaBody.class));
        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class);
                MockedStatic<TickingPlace> places = mockStatic(TickingPlace.class)) {
            bukkit.when(() -> Bukkit.getWorld(this.id)).thenReturn(this.world);
            places.when(() -> TickingPlace.isOpen(any())).thenReturn(true);
            this.gondola.keep();
            when(old.isGone()).thenReturn(true);
            when(old.hasSeats()).thenReturn(true);
            this.gondola.keep();
            verify(this.cars, times(1)).build(any());
            when(old.hasSeats()).thenReturn(false);
            this.gondola.keep();
            verify(this.cars, times(2)).build(any());
        }
    }

    /** On the floor between the benches, and not where somebody else has theirs. */
    @Test
    void everySeatHasAPlaceForAPet() {
        List<GondolaModel.Seat> places =
                GondolaModel.SEATS.stream().map(GondolaModel::companion).toList();
        assertEquals(places.size(), new HashSet<>(places).size());
        for (int i = 0; i < places.size(); i++) {
            GondolaModel.Seat seat = GondolaModel.SEATS.get(i);
            assertTrue(Math.abs(places.get(i).x()) < Math.abs(seat.x()), "under the bench");
            assertEquals(seat.z(), places.get(i).z());
        }
    }
}
