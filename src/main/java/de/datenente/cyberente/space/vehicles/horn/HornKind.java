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
package de.datenente.cyberente.space.vehicles.horn;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/** The horns of the vehicles. Which ones a vehicle has is in {@link HornGroup}. */
public enum HornKind {
    /** Two short tones (default). */
    CLASSIC("classic", "klassisch", "vehicle.horn.classic"),
    /** A short cheerful tune. */
    MELODY("melody", "melodie", "vehicle.horn.melody"),
    /** Two alternating tones like a German emergency vehicle (Martinshorn). */
    SIREN("siren", "martinshorn", "vehicle.horn.siren"),
    /** A long, deep air horn like a truck. */
    TRUCK("truck", "lkw", "vehicle.horn.truck"),
    /** A bicycle bell. */
    BELL("bell", "klingel", "vehicle.horn.bell"),
    /** A very deep, long ship's horn. */
    BOAT("boat", "boot", "vehicle.horn.boat"),
    /** A wobbling tone up and down, for spaceships. */
    UFO("ufo", "ufo", "vehicle.horn.ufo"),

    // How they sound is in BuiltInHorns
    BUS("bus", "bus", "vehicle.horn.bus"),
    DOOR_CHIME("door_chime", "haltegong", "vehicle.horn.door-chime"),
    FOGHORN("foghorn", "nebelhorn", "vehicle.horn.foghorn"),
    SHIP_BELL("ship_bell", "schiffsglocke", "vehicle.horn.ship-bell"),
    PULSE("pulse", "impuls", "vehicle.horn.pulse"),
    RED_ALERT("red_alert", "alarm", "vehicle.horn.red-alert"),
    AIR_HORN("air_horn", "fanfare", "vehicle.horn.air-horn"),
    CABIN_CHIME("cabin_chime", "bordgong", "vehicle.horn.cabin-chime"),
    PROPELLER("propeller", "propeller", "vehicle.horn.propeller");

    /** Name in commands and in the player data. */
    private final String id;
    /** German name in commands. */
    private final String german;
    /** Message key of the display name. */
    private final String messageKey;

    HornKind(String id, String german, String messageKey) {
        this.id = id;
        this.german = german;
        this.messageKey = messageKey;
    }

    public String id() {
        return this.id;
    }

    public String messageKey() {
        return this.messageKey;
    }

    /** From an input or stored name (English or German, any case). */
    public static Optional<HornKind> parse(String input) {
        String name = input.toLowerCase(Locale.ROOT);
        return Arrays.stream(values())
                .filter(kind -> kind.id.equals(name) || kind.german.equals(name))
                .findFirst();
    }

    /** The English names as choices (no German twins in the suggestions). */
    public static List<String> inputs() {
        return HornGroup.IN_USE.stream()
                .flatMap(group -> group.horns().stream())
                .map(HornKind::id)
                .toList();
    }
}
