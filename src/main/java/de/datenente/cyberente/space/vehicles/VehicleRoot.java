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

import org.bukkit.Location;
import org.bukkit.entity.Marker;

/** The saved part of a {@link Vehicle}: a {@link Marker} that follows it. On the region of the vehicle. */
public final class VehicleRoot {

    private final Marker marker;
    private final boolean folia;

    /** Where the marker is, or is on its way to. */
    private Location place;

    /** Folia: the marker is being teleported and may look invalid. */
    private volatile boolean moving;

    public VehicleRoot(Marker marker, boolean folia) {
        this.marker = marker;
        this.folia = folia;
        this.place = marker.getLocation();
    }

    /** A new marker only takes the place over, not where it looks: every vehicle would look to the south. */
    public static void turn(Marker marker, Location place) {
        marker.setRotation(place.getYaw(), 0f);
    }

    public Marker marker() {
        return this.marker;
    }

    public Location place() {
        return this.place.clone();
    }

    public boolean isMoving() {
        return this.moving;
    }

    /** Unloaded without the vehicle, or removed by a command. */
    public boolean isGone() {
        return !this.moving && !this.marker.isValid();
    }

    /**
     * Moves the marker.
     *
     * @return whether it was somewhere else before
     */
    public boolean moveTo(Location target) {
        if (this.moving || target.equals(this.place)) return false;
        this.place = target.clone();
        if (this.folia) {
            this.moving = true;
            this.marker.teleportAsync(target).whenComplete((moved, problem) -> this.moving = false);
        } else {
            this.marker.teleport(target);
        }
        return true;
    }
}
