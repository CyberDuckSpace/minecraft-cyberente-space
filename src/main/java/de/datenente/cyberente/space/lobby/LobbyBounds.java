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
package de.datenente.cyberente.space.lobby;

import org.bukkit.Location;
import org.bukkit.util.Vector;

/** The space around the station of a lobby that nobody should leave: a cylinder with room for ships at the docks. */
public final class LobbyBounds {

    static final int RADIUS = OuterRingBlueprint.RADIUS + 20;
    static final int TOP = LobbyGenerator.FLOOR_Y + 50;

    /** Below the station, long before the void would hurt. */
    static final int BOTTOM = LobbyGenerator.FLOOR_Y - 24;

    private LobbyBounds() {}

    /** Only looks at the coordinates: whether the world is a lobby is up to the caller. */
    public static boolean contains(Location place) {
        return !isBeside(place) && place.getY() >= BOTTOM && place.getY() <= TOP;
    }

    /** The direction back inside with the length 1, zero for a place that is inside. */
    public static Vector back(Location place) {
        if (contains(place)) return new Vector();
        Vector direction = new Vector();
        if (isBeside(place)) direction.add(new Vector(-place.getX(), 0, -place.getZ()).normalize());
        if (place.getY() > TOP) direction.setY(-1);
        if (place.getY() < BOTTOM) direction.setY(1);
        return direction.normalize();
    }

    private static boolean isBeside(Location place) {
        return place.getX() * place.getX() + place.getZ() * place.getZ() > RADIUS * RADIUS;
    }
}
