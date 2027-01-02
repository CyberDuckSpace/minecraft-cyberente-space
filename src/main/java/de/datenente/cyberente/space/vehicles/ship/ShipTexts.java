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

import de.datenente.cyberente.space.vehicles.Fleet;

/**
 * The keys of the messages that name the ship: the UFO has its own.
 *
 * @param fleet what every kind of vehicle says
 * @param controlsJava how it is flown
 * @param blocked something is above it at the start
 * @param failed no place to land was found
 */
record ShipTexts(Fleet.Texts fleet, String controlsJava, String controlsBedrock, String blocked, String failed) {

    static final ShipTexts UFO = new ShipTexts(
            new Fleet.Texts(
                    "ufo.disabled",
                    "ufo.occupied",
                    "ufo.full",
                    "ufo.boarded",
                    "ufo.place.no-space",
                    "ufo.place.chunk-full"),
            "ufo.controls.bar-java",
            "ufo.controls.bar-bedrock",
            "ufo.trip.blocked",
            "ufo.trip.failed");

    static final ShipTexts SHIPS = new ShipTexts(
            new Fleet.Texts(
                    "ship.disabled",
                    "ship.occupied",
                    "ship.full",
                    "ship.boarded",
                    "ship.place.no-space",
                    "ship.place.chunk-full"),
            "ship.controls.bar-java",
            "ship.controls.bar-bedrock",
            "ship.trip.blocked",
            "ship.trip.failed");

    /** Planes make no trips; they are steered like the ships. */
    static final ShipTexts PLANES = new ShipTexts(
            new Fleet.Texts(
                    "plane.disabled",
                    "plane.occupied",
                    "plane.full",
                    "plane.boarded",
                    "plane.place.no-space",
                    "plane.place.chunk-full"),
            "ship.controls.bar-java",
            "ship.controls.bar-bedrock",
            "ship.trip.blocked",
            "ship.trip.failed");
}
