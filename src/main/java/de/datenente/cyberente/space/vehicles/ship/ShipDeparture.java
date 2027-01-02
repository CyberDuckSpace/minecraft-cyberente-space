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

import de.datenente.cyberente.travel.TravelFade;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import org.bukkit.Location;
import org.bukkit.entity.Player;

/**
 * A ship is about to leave its world: everybody in it goes dark first ({@link TravelFade}), the ship flies on until then. It
 * leaves with all of them at once, so nobody stays behind, and if it does not leave, nobody has got out. On the region of the
 * ship.
 */
final class ShipDeparture {

    /** One of the riders. The fade answers on their thread. */
    private static final class Traveller {

        /** Ends the darkness. */
        private final CompletableFuture<Boolean> arrived = new CompletableFuture<>();

        private volatile boolean isDark;
        private volatile boolean isStaying;
    }

    private final Map<UUID, Traveller> travellers = new ConcurrentHashMap<>();

    /** @param destination only to see that it is far */
    ShipDeparture(TravelFade fade, List<Player> riders, Location destination) {
        riders.forEach(rider -> darken(fade, rider, destination));
    }

    private void darken(TravelFade fade, Player rider, Location destination) {
        Traveller traveller = new Traveller();
        this.travellers.put(rider.getUniqueId(), traveller);
        fade.depart(rider, destination, () -> {
                    traveller.isDark = true;
                    return traveller.arrived;
                })
                // It was called off before it got dark
                .whenComplete((moved, problem) -> traveller.isStaying = !traveller.isDark);
    }

    /** Whether it is dark for all who come along. */
    boolean isReady() {
        return this.travellers.values().stream().allMatch(traveller -> traveller.isDark || traveller.isStaying);
    }

    /** Whether they died, left or chose another journey in the meantime. */
    boolean isStaying(Player rider) {
        Traveller traveller = this.travellers.get(rider.getUniqueId());
        return traveller != null && traveller.isStaying;
    }

    /** The ship leaves with these; whoever has got out in the dark sees again. */
    void leaveWith(List<Player> riders) {
        Set<UUID> aboard = riders.stream().map(Player::getUniqueId).collect(Collectors.toSet());
        this.travellers.forEach((id, traveller) -> {
            if (!aboard.contains(id)) traveller.arrived.complete(false);
        });
    }

    /** The journey of this rider is over; they see again. From any thread. */
    void finish(Player rider, boolean moved) {
        Traveller traveller = this.travellers.get(rider.getUniqueId());
        if (traveller != null) traveller.arrived.complete(moved);
    }

    /** The ship stays: whoever is still in the dark sees again. From any thread. */
    void cancel() {
        this.travellers.values().forEach(traveller -> traveller.arrived.complete(false));
    }
}
