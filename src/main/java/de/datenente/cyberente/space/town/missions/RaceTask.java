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
package de.datenente.cyberente.space.town.missions;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.missions.Assignment;
import de.datenente.cyberente.space.missions.MissionType;
import de.datenente.cyberente.space.town.TownLayout;
import de.datenente.cyberente.space.town.TownPlace;
import java.util.Optional;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.World;

/** Laps with a boat through the gates on the pond, each against the clock; see {@link RaceWork}. */
record RaceTask(Messages messages, TownSpots spots) implements TownTask {

    /** In {@code missions.json}. */
    static final String TYPE = "pond_race";

    /** Where a race begins. */
    record Start(TownPlace town, PondCourse course, Location jetty, Location water) {

        /** Where a place is on the course. */
        PondCourse.Point point(Location place) {
            return new PondCourse.Point(
                    place.getX() - this.town.middle().x(),
                    place.getZ() - this.town.middle().z());
        }
    }

    @Override
    public MissionType defaultType() {
        return MissionType.TRANSPORT;
    }

    @Override
    public Component goal(int amount) {
        return this.messages.text("town.mission.race.goal", amount);
    }

    @Override
    public Optional<Location> place(Assignment assignment, World here) {
        return this.spots.first(TownLayout.Kind.JETTY, here);
    }

    /** At the first jetty, with the first way into the water that begins there. */
    Optional<Start> start(World here) {
        TownPlace town = this.spots.town(here).orElse(null);
        if (town == null) return Optional.empty();
        TownLayout layout = town.layout();
        PondCourse course = PondCourse.of(layout).orElse(null);
        TownLayout.Spot jetty =
                layout.spots(TownLayout.Kind.JETTY).stream().findFirst().orElse(null);
        if (course == null || jetty == null) return Optional.empty();
        return layout.waysFrom(jetty.id()).stream()
                .filter(way -> way.movement() == TownLayout.Movement.SWIM)
                .flatMap(way -> way.other(jetty.id()).stream())
                .flatMap(id -> layout.spot(id).stream())
                .findFirst()
                .flatMap(water -> town.at(jetty)
                        .flatMap(land -> town.at(water).map(place -> new Start(town, course, land, place))));
    }

    @Override
    public boolean isOpen() {
        return this.spots.has(TownLayout.Kind.JETTY, 1) && this.spots.has(TownLayout.Kind.BUOY, 4);
    }
}
