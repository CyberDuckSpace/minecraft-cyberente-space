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
package de.datenente.cyberente.space.missions;

import java.util.Optional;
import java.util.Set;
import org.bukkit.Location;
import org.jspecify.annotations.Nullable;

/** Where a player has to go for a mission, for the menu, the chat and the sidebar. */
public sealed interface Way {

    /**
     * A place.
     *
     * @param planet null if the world is none
     * @param room the building there, null for the open field
     */
    record At(
            int x,
            int z,
            String world,
            @Nullable Planet planet,
            @Nullable Room room) implements Way {}

    /** One of these people. */
    record By(Set<Leader> leaders) implements Way {}

    /** It is done where the player has to go anyway. */
    record OnSite() implements Way {}

    /** Buildings where somebody is brought to. */
    enum Room {
        GARAGE("mission.delivery.garage"),
        MARS_STATION("mission.delivery.mars-station"),
        VERDANIA_STATION("mission.delivery.verdania-station");

        private final String textKey;

        Room(String textKey) {
            this.textKey = textKey;
        }

        String textKey() {
            return this.textKey;
        }
    }

    static Way to(Location place, @Nullable Room room) {
        Optional<Planet> planet = Planet.of(place.getWorld());
        return new At(place.getBlockX(), place.getBlockZ(), place.getWorld().getName(), planet.orElse(null), room);
    }
}
