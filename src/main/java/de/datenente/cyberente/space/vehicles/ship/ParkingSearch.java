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

import de.datenente.cyberente.space.vehicles.ship.LandingQueue.Berth;
import de.datenente.cyberente.space.vehicles.ship.ParkingOffer.Place;
import de.datenente.cyberente.space.vehicles.ship.ParkingPlaces.Choice;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import org.bukkit.Location;
import org.jspecify.annotations.Nullable;

/** Goes through places one after the other, each on its region, until one is free. The answer comes on any thread. */
final class ParkingSearch {

    private final ShipLanding landing;
    private final UUID ship;
    private final int ground;

    /** @param ground half the width of the ground the ship needs */
    ParkingSearch(ShipLanding landing, UUID ship, int ground) {
        this.landing = landing;
        this.ship = ship;
        this.ground = ground;
    }

    /** Looks at a few places, null if none of them is free. */
    private interface Look<T> {

        void at(List<Location> spots, Consumer<@Nullable T> found);
    }

    /** What kind of place is free; nothing is taken. */
    void look(List<Choice> choices, Consumer<Place> found) {
        ParkingSearch.<Location>first(
                choices.iterator(),
                (spots, answer) -> this.landing.findFree(this.ship, spots, this.ground, answer),
                (choice, spot) -> found.accept(spot == null ? Place.NONE : choice.kind()));
    }

    /** Takes the first free place, null if there is none. Whoever gets it has to release it. */
    void reserve(List<Choice> choices, Consumer<@Nullable Berth> found) {
        ParkingSearch.<Berth>first(
                choices.iterator(),
                (spots, answer) -> this.landing.reserveFree(this.ship, spots, this.ground, answer),
                (choice, berth) -> found.accept(berth));
    }

    private interface Answer<T> {

        /** @param found null if there is none, then the choice is, too */
        void accept(@Nullable Choice choice, @Nullable T found);
    }

    private static <T> void first(Iterator<Choice> choices, Look<T> look, Answer<T> answer) {
        if (!choices.hasNext()) {
            answer.accept(null, null);
            return;
        }
        Choice choice = choices.next();
        look.at(choice.spots(), found -> {
            if (found == null) first(choices, look, answer);
            else answer.accept(choice, found);
        });
    }
}
