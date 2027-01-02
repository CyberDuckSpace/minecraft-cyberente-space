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
package de.datenente.cyberente.space.bases;

import de.datenente.cyberente.space.missions.Planet;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;

/**
 * A protected base, for players and other parts of the plugin.
 *
 * @param id the same as the one of its warp; different planets have different ones, several worlds of a planet do not
 * @param name for players
 * @param place where somebody arrives, with its world
 * @param isFound whether any player has been there; main stations are always known. Who knows it is up to {@link BaseSight}
 */
public record OfficialBase(String id, Component name, Kind kind, Location place, boolean isFound) {

    private static final String ABOUT = "base.about.";

    /** Before the planet: new side bases need no text of their own. */
    private static final String ABOUT_SIDE = ABOUT + "side-";

    public enum Kind {
        MAIN,
        SIDE,
        /** Made by an admin with {@code /bases admin create}. */
        OWN,
        /** Where everybody arrives. It is no planet and none of the {@link BaseDirectory}, so nothing but {@code /bases} knows it. */
        SPACE_STATION,
        /** A town like that of the ducks. It is none of the {@link BaseDirectory}, as it has no storage and no place for ships. */
        TOWN
    }

    /** What the base is and why one goes there, in {@code messages.json}. */
    String aboutKey() {
        return switch (this.kind) {
            case SPACE_STATION -> "base.about.space-station";
            case TOWN -> ABOUT + this.id;
            case OWN -> "base.about.own";
            case MAIN, SIDE -> aboutKey(this.kind, planet());
        };
    }

    /** Where it is: its planet, or where else. */
    String whereKey() {
        return this.kind == Kind.SPACE_STATION ? "base.orbit" : planet().nameKey();
    }

    private Planet planet() {
        return Planet.of(this.place.getWorld()).orElseThrow();
    }

    /** The same text for all bases of this kind on a planet. */
    public static String aboutKey(Kind kind, Planet planet) {
        return (kind == Kind.SIDE ? ABOUT_SIDE : ABOUT) + planet.id();
    }
}
