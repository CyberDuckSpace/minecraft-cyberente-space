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

import de.datenente.cyberente.space.vehicles.car.Car;
import de.datenente.cyberente.space.vehicles.controls.VehicleAction;
import de.datenente.cyberente.space.vehicles.horn.HornKind;
import de.datenente.cyberente.space.vehicles.horn.Horns;
import de.datenente.cyberente.space.vehicles.model.CarColors;
import de.datenente.cyberente.space.vehicles.owners.Owners;
import de.datenente.cyberente.space.vehicles.ship.Ship;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Marker;
import org.bukkit.entity.Pig;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/**
 * Something players place, ride and pack again ({@link Car}, {@link Ship}). Only its root is saved in the world; the
 * {@link Fleet} builds the rest around it. Everything here runs on the region of the vehicle.
 */
public interface Vehicle {

    Marker root();

    /** Where the driver sits; the region of the vehicle is the one of its seat. */
    Pig seat();

    boolean isRemoved();

    boolean isPassengerSeat(Entity entity);

    @Nullable Player driver();

    /** A free passenger seat, or null if the vehicle is full (or has none). */
    @Nullable Pig freeSeat();

    /** Everybody in the vehicle. */
    List<Player> riders();

    /** Counts while the vehicle is there. */
    int ticks();

    // region What it can do
    /** Everything the driver can do, the horn included: keys, bar, menu and {@code /vehicle} come from here. */
    VehicleTools tools();

    /** Whether the driver can do this now; asked with every use. */
    default boolean canUse(VehicleAction action) {
        return true;
    }

    /** Whether this is what the driver clicks right with an empty hand. */
    default boolean isGrip(Entity entity) {
        return false;
    }

    /** Paints it, also while it moves. */
    void setColor(String color);

    /** A key of {@link CarColors#BLOCKS}, or null for the usual look. */
    @Nullable String color();

    /** The horn only this vehicle has, or null: then its driver chooses, see {@link Horns}. */
    default @Nullable HornKind ownHorn() {
        return null;
    }

    /** From now on it has the one of its driver. */
    default void dropOwnHorn() {}

    /** Opens what it carries, for somebody next to it; empty if it has no hold. */
    default Optional<Consumer<Player>> hold() {
        return Optional.empty();
    }

    /** Whose it is, see {@link Owners}; null if it was placed before that was saved. */
    @Nullable UUID owner();

    void setOwner(UUID owner);

    /** Turns it into an item for a player next to it, or for its driver if they are alone in it. */
    void pack(Player player);
    // endregion

    /** Shows a player the look their client can draw. */
    void showTo(Player viewer);

    /** A player hits the vehicle; true if it falls apart now. */
    boolean hit();

    /** How many more hits it takes until then. */
    int hitsLeft();

    /**
     * Moves the root to the vehicle.
     *
     * @return whether the vehicle has moved since the last time
     */
    boolean save();

    /** Where somebody who sits here gets out, if there is a free place next to the vehicle. */
    @Nullable Location exit(Entity seat);

    /** Removes everything but the root; everybody in it is ejected. */
    void removeBody();

    /** Like {@link #removeBody} while the chunk unloads. */
    void removeBodyLater();
}
