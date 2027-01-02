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
package de.datenente.cyberente.space.vehicles.ship.animals;

import de.datenente.cyberente.space.vehicles.ship.Ship;
import de.datenente.cyberente.space.vehicles.ship.ShipFleet;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/**
 * The rescue ships for the rest of the plugin, first of all the missions: they say who may get into the boxes besides
 * animals ({@link #welcome}), hear when somebody gets in or out, and can ask a ship themselves ({@link #takeIn}).
 */
public final class RescueShips {

    /**
     * Whom the ships may take along.
     *
     * <p>Whoever gets out of a box is a new entity with a new UUID but the same data: tell guests by a mark in their
     * PersistentDataContainer. They can come out hours later, on another planet or after a restart. Everything is called on
     * the region of the guest.
     */
    public interface Guests {

        boolean isGuest(LivingEntity somebody);

        /**
         * The guest gets into a box; the entity is removed right after this.
         *
         * @param pilot null if {@link #takeIn} brought them in and nobody flies
         */
        default void loaded(LivingEntity guest, @Nullable Player pilot) {}

        /** The guest stands next to the ship. */
        default void unloaded(LivingEntity guest, Player pilot) {}
    }

    private final List<Guests> guests = new CopyOnWriteArrayList<>();

    /** The ships of all kinds. */
    private final List<ShipFleet> fleets = new CopyOnWriteArrayList<>();

    public void add(ShipFleet fleet) {
        this.fleets.add(fleet);
    }

    public void welcome(Guests more) {
        this.guests.add(more);
    }

    // region For the missions
    /** Whether a rescue ship with a free box is this close. On the region of the place. */
    public boolean isNear(Location place, double distance) {
        return find(place, distance) != null;
    }

    /**
     * Puts somebody into the next rescue ship that has a free box; then the entity is gone. On the region of the entity.
     *
     * @return false if there is no such ship within this distance
     */
    public boolean takeIn(LivingEntity somebody, double distance) {
        Ship ship = find(somebody.getLocation(), distance);
        return ship != null && boxes(ship) instanceof RescueBoxes boxes && boxes.take(somebody, ship.driver());
    }

    private @Nullable Ship find(Location place, double distance) {
        for (Entity entity : place.getWorld().getNearbyEntities(place, distance, distance, distance)) {
            for (ShipFleet fleet : this.fleets) {
                Ship ship = fleet.of(entity);
                if (ship == null || ship.isRemoved()) continue;
                RescueBoxes boxes = boxes(ship);
                if (boxes != null && boxes.hasRoom()) return ship;
            }
        }
        return null;
    }

    private static @Nullable RescueBoxes boxes(Ship ship) {
        return ship.ability() instanceof RescueBoxes boxes ? boxes : null;
    }
    // endregion

    // region For the ships
    boolean isGuest(LivingEntity somebody) {
        return this.guests.stream().anyMatch(some -> some.isGuest(somebody));
    }

    void loaded(LivingEntity somebody, @Nullable Player pilot) {
        for (Guests some : this.guests) {
            if (some.isGuest(somebody)) some.loaded(somebody, pilot);
        }
    }

    void unloaded(LivingEntity somebody, Player pilot) {
        for (Guests some : this.guests) {
            if (some.isGuest(somebody)) some.unloaded(somebody, pilot);
        }
    }
    // endregion
}
