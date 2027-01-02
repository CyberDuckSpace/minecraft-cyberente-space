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

import de.datenente.cyberente.camera.CameraPath;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.lobby.TutorialSpot;
import de.datenente.cyberente.space.missions.Leader;
import de.datenente.cyberente.space.tour.TourStep;
import java.util.Optional;
import org.jspecify.annotations.Nullable;

/** What a player can learn in the Space Station: the main tutorial in this order, and single ones beside it. */
enum TutorialStop implements TourStep {
    WELCOME(
            Part.MAIN,
            "welcome",
            "tutorial.place.welcome",
            "tutorial.stop.welcome",
            Leader.ORION,
            TutorialSpot.ORION,
            null,
            null,
            null),
    STATION(
            Part.MAIN,
            "station",
            "tutorial.place.station",
            "tutorial.stop.station",
            Leader.ORION,
            TutorialSpot.ORION,
            null,
            StationFlights.AROUND_THE_STATION,
            null),
    MENU(
            Part.MAIN,
            "menu",
            "tutorial.place.menu",
            "tutorial.stop.menu",
            Leader.ORION,
            TutorialSpot.ORION,
            null,
            null,
            TaskKind.MENU),
    SUIT(
            Part.MAIN,
            "suit",
            "tutorial.place.suit",
            "tutorial.stop.suit",
            Leader.LUNA,
            TutorialSpot.MOON_GROUND,
            Feature.SUIT,
            StationFlights.INTO_THE_TRAINING,
            TaskKind.SUIT),
    VEHICLE(
            Part.MAIN,
            "vehicle",
            "tutorial.place.vehicle",
            "tutorial.stop.vehicle",
            Leader.ARES,
            TutorialSpot.MARS_GROUND,
            Feature.CARS,
            null,
            TaskKind.RIDE),
    MOON(
            Part.SIDE,
            "moon",
            "tutorial.place.moon",
            "tutorial.stop.moon",
            Leader.LUNA,
            TutorialSpot.MOON_MODEL,
            Feature.MOON,
            StationFlights.INTO_THE_BASES,
            TaskKind.CRYSTAL),
    MARS(
            Part.SIDE,
            "mars",
            "tutorial.place.mars",
            "tutorial.stop.mars",
            Leader.ARES,
            TutorialSpot.MARS_MODEL,
            Feature.MARS,
            null,
            TaskKind.TARGETS),
    EARTH(
            Part.SIDE,
            "earth",
            "tutorial.place.earth",
            "tutorial.stop.earth",
            Leader.GAIA,
            TutorialSpot.EARTH_MODEL,
            Feature.EARTH,
            null,
            TaskKind.DUCK),
    VERDANIA(
            Part.SIDE,
            "verdania",
            "tutorial.place.verdania",
            "tutorial.stop.verdania",
            Leader.SILVA,
            TutorialSpot.VERDANIA_MODEL,
            Feature.VERDANIA,
            null,
            TaskKind.PLANTS),
    FAREWELL(
            Part.MAIN,
            "farewell",
            "tutorial.place.farewell",
            "tutorial.stop.farewell",
            Leader.ORION,
            TutorialSpot.ORION,
            null,
            null,
            null);

    enum Part {
        /** The basics, one after the other. All of them together bring the {@link StarterPack}. */
        MAIN,
        /** Whoever wants to know more: each one alone, whenever he wants. */
        SIDE
    }

    /** What the player does there himself. */
    enum TaskKind {
        MENU,
        SUIT,
        RIDE,
        /** Mines a crystal that only he sees. */
        CRYSTAL,
        TARGETS,
        /** Finds a duck that hides. */
        DUCK,
        PLANTS
    }

    private final Part part;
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
            Part part,
            String id,
            String nameKey,
            String linesKey,
            Leader guide,
            TutorialSpot spot,
            @Nullable Feature feature,
            @Nullable CameraPath flight,
            @Nullable TaskKind task) {
        this.part = part;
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

    boolean isSide() {
        return this.part == Part.SIDE;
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
