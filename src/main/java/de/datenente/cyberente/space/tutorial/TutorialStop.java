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
package de.datenente.cyberente.space.tutorial;

import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.lobby.TutorialSpot;
import de.datenente.cyberente.space.missions.Leader;
import de.datenente.cyberente.space.tour.TourStep;
import java.util.Optional;
import org.jspecify.annotations.Nullable;

/** What a new player sees in the Space Station, in this order. */
enum TutorialStop implements TourStep {
    WELCOME(
            "welcome",
            "tutorial.place.welcome",
            "tutorial.stop.welcome",
            Leader.ORION,
            TutorialSpot.ORION,
            null,
            null,
            null),
    STATION(
            "station",
            "tutorial.place.station",
            "tutorial.stop.station",
            Leader.ORION,
            TutorialSpot.ORION,
            null,
            CameraPath.AROUND_THE_STATION,
            null),
    MENU(
            "menu",
            "tutorial.place.menu",
            "tutorial.stop.menu",
            Leader.ORION,
            TutorialSpot.ORION,
            null,
            null,
            TaskKind.MENU),
    SUIT(
            "suit",
            "tutorial.place.suit",
            "tutorial.stop.suit",
            Leader.LUNA,
            TutorialSpot.MOON_GROUND,
            Feature.SUIT,
            CameraPath.INTO_THE_TRAINING,
            TaskKind.SUIT),
    VEHICLE(
            "vehicle",
            "tutorial.place.vehicle",
            "tutorial.stop.vehicle",
            Leader.ARES,
            TutorialSpot.MARS_GROUND,
            Feature.CARS,
            null,
            TaskKind.RIDE),
    MOON(
            "moon",
            "tutorial.place.moon",
            "tutorial.stop.moon",
            Leader.LUNA,
            TutorialSpot.MOON_MODEL,
            Feature.MOON,
            CameraPath.INTO_THE_BASES,
            null),
    MARS(
            "mars",
            "tutorial.place.mars",
            "tutorial.stop.mars",
            Leader.ARES,
            TutorialSpot.MARS_MODEL,
            Feature.MARS,
            null,
            null),
    EARTH(
            "earth",
            "tutorial.place.earth",
            "tutorial.stop.earth",
            Leader.GAIA,
            TutorialSpot.EARTH_MODEL,
            Feature.EARTH,
            null,
            null),
    VERDANIA(
            "verdania",
            "tutorial.place.verdania",
            "tutorial.stop.verdania",
            Leader.SILVA,
            TutorialSpot.VERDANIA_MODEL,
            Feature.VERDANIA,
            null,
            null),
    FAREWELL(
            "farewell",
            "tutorial.place.farewell",
            "tutorial.stop.farewell",
            Leader.ORION,
            TutorialSpot.ORION,
            null,
            null,
            null);

    /** What the player does there himself. */
    enum TaskKind {
        MENU,
        SUIT,
        RIDE
    }

    private final String id;
    private final String nameKey;
    private final String linesKey;
    private final Leader guide;
    private final TutorialSpot spot;
    private final @Nullable Feature feature;
    private final @Nullable CameraPath flight;
    private final @Nullable TaskKind task;

    /**
     * @param feature the stop is left out while it is off
     * @param flight only for Java players
     */
    TutorialStop(
            String id,
            String nameKey,
            String linesKey,
            Leader guide,
            TutorialSpot spot,
            @Nullable Feature feature,
            @Nullable CameraPath flight,
            @Nullable TaskKind task) {
        this.id = id;
        this.nameKey = nameKey;
        this.linesKey = linesKey;
        this.guide = guide;
        this.spot = spot;
        this.feature = feature;
        this.flight = flight;
        this.task = task;
    }

    @Override
    public String id() {
        return this.id;
    }

    @Override
    public String nameKey() {
        return this.nameKey;
    }

    /** What the guide says, one sentence after the other. */
    String linesKey() {
        return this.linesKey;
    }

    Leader guide() {
        return this.guide;
    }

    TutorialSpot spot() {
        return this.spot;
    }

    Optional<Feature> feature() {
        return Optional.ofNullable(this.feature);
    }

    Optional<CameraPath> flight() {
        return Optional.ofNullable(this.flight);
    }

    Optional<TaskKind> task() {
        return Optional.ofNullable(this.task);
    }
}
