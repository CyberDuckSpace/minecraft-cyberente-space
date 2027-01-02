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
package de.datenente.cyberente.space.vehicles.ship;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.travel.TravelFade;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ShipDepartureTest {

    /** What the fade waits for: the journey it starts, and what it tells then. */
    private record Waiting(Supplier<CompletableFuture<Boolean>> journey, CompletableFuture<Boolean> told) {

        /** It is dark. */
        void start() {
            this.journey.get().thenAccept(this.told::complete);
        }

        /** The player died, left or chose another journey. */
        void callOff() {
            this.told.complete(false);
        }
    }

    private final Player pilot = player(1);
    private final Player passenger = player(2);
    private final TravelFade fade = mock(TravelFade.class);
    private final Map<Player, Waiting> waiting = new HashMap<>();

    private static Player player(long id) {
        Player player = mock(Player.class);
        when(player.getUniqueId()).thenReturn(new UUID(0, id));
        return player;
    }

    @BeforeEach
    void theFadeWaits() {
        when(this.fade.depart(any(), any(), any())).thenAnswer(call -> {
            Waiting now = new Waiting(call.getArgument(2), new CompletableFuture<>());
            this.waiting.put(call.getArgument(0), now);
            return now.told();
        });
    }

    private ShipDeparture depart() {
        return new ShipDeparture(this.fade, List.of(this.pilot, this.passenger), mock(Location.class));
    }

    private Boolean told(Player player) {
        return this.waiting.get(player).told().getNow(null);
    }

    @Test
    void theShipWaitsUntilItIsDarkForAll() {
        ShipDeparture departure = depart();
        this.waiting.get(this.pilot).start();
        assertFalse(departure.isReady());
        this.waiting.get(this.passenger).start();
        assertTrue(departure.isReady());
        assertFalse(departure.isStaying(this.pilot));
        assertEquals(null, told(this.pilot), "dark until they have arrived");
        departure.finish(this.pilot, true);
        assertEquals(true, told(this.pilot));
        assertEquals(null, told(this.passenger));
    }

    /** Whoever has switched it off starts at once. */
    @Test
    void withoutTheFadeItIsReadyAtOnce() {
        when(this.fade.depart(any(), any(), any()))
                .thenAnswer(call -> call.<Supplier<CompletableFuture<Boolean>>>getArgument(2)
                        .get());
        assertTrue(depart().isReady());
    }

    @Test
    void whoeverDoesNotComeDoesNotHoldUpTheOthers() {
        ShipDeparture departure = depart();
        this.waiting.get(this.passenger).callOff();
        assertFalse(departure.isReady());
        this.waiting.get(this.pilot).start();
        assertTrue(departure.isReady());
        assertTrue(departure.isStaying(this.passenger));
        assertFalse(departure.isStaying(this.pilot));
    }

    @Test
    void everybodySeesAgainWhenTheShipStays() {
        ShipDeparture departure = depart();
        this.waiting.values().forEach(Waiting::start);
        departure.cancel();
        assertEquals(false, told(this.pilot));
        assertEquals(false, told(this.passenger));
    }

    @Test
    void whoeverGotOutInTheDarkSeesAgain() {
        ShipDeparture departure = depart();
        this.waiting.values().forEach(Waiting::start);
        departure.leaveWith(List.of(this.pilot));
        assertEquals(null, told(this.pilot));
        assertEquals(false, told(this.passenger));
    }
}
