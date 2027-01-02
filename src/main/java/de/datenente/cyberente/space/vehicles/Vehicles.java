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

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

/** The fleets of all kinds of vehicles. Call on the thread of the player. */
final class Vehicles {

    private final List<Fleet<?>> fleets = new CopyOnWriteArrayList<>();

    void add(Fleet<?> fleet) {
        this.fleets.add(fleet);
    }

    /** What this player drives. */
    Optional<Vehicle> drivenBy(Player player) {
        return this.fleets.stream()
                .<Vehicle>map(fleet -> fleet.drivenBy(player))
                .filter(Objects::nonNull)
                .findFirst();
    }

    /** Whether this player sits in one that is closed. */
    boolean isInCabin(Player player) {
        Entity seat = player.getVehicle();
        return seat != null
                && this.fleets.stream()
                        .<Vehicle>map(fleet -> fleet.of(seat))
                        .anyMatch(vehicle -> vehicle != null && vehicle.hasCabin());
    }

    /** The player sees all vehicles anew. */
    void showTo(Player player) {
        this.fleets.forEach(fleet -> fleet.showTo(player));
    }

    /** The server stops; after the scheduler. */
    void close() {
        this.fleets.forEach(Fleet::clean);
    }
}
