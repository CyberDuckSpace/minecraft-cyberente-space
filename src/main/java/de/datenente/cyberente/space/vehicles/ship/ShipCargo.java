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

import de.datenente.cyberente.menu.MenuEntry;
import java.util.List;
import java.util.function.Consumer;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/** The cargo boxes in ships. Which box is where knows only the database; the ships ask here. On the region of the ship. */
public interface ShipCargo {

    /** The database has not answered yet: there may be boxes in it. */
    int UNKNOWN = -1;

    /** Before there are any. */
    ShipCargo NONE = new ShipCargo() {};

    /** Whether ships take new boxes and nothing loose any more. */
    default boolean isOn() {
        return false;
    }

    /** How many are in it, or {@link #UNKNOWN}. */
    default int count(Ship ship) {
        return 0;
    }

    /** Every tick, also while it is parked. */
    default void tick(Ship ship) {}

    /** It has no body any more. */
    default void gone(Ship ship) {}

    /**
     * The window with the boxes.
     *
     * @param more buttons besides them
     * @param back the menu before; null if there is none
     */
    default void show(Player player, Ship ship, List<MenuEntry> more, @Nullable Consumer<Player> back) {}

    /** The last one that may leave gets out and sinks to the ground. @return false if there is none */
    default boolean letDownLast(Player pilot, Ship ship, Location place) {
        return false;
    }

    /**
     * One tick of the beam below the ship.
     *
     * @param pulls whether boxes come up; otherwise those that hang in it stay there
     * @return how many hang in it
     */
    default int beam(Player pilot, Ship ship, boolean pulls) {
        return 0;
    }

    /** The beam lets go. */
    default void dropBeam(Ship ship) {}
}
