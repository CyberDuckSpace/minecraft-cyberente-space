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
package de.datenente.cyberente.space.compass;

import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.LodestoneTracker;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/** Where the needle of a compass on board points: to the destination, otherwise to the main base. */
public final class Needle {

    private Needle() {}

    /**
     * It only changes with the destination and the world: each new place is an item for the client.
     *
     * @param home the main base of this world
     * @return null if there is nothing to show in this world
     */
    static @Nullable Location target(World here, @Nullable Destination destination, @Nullable Location home) {
        boolean isHere = destination != null && here.equals(destination.place().getWorld());
        return isHere ? destination.place() : home;
    }

    /** Lets the needle of this item point there; the item has to look like a compass. */
    public static void point(ItemStack compass, Location target) {
        // There is no lodestone
        compass.setData(DataComponentTypes.LODESTONE_TRACKER, LodestoneTracker.lodestoneTracker(target, false));
    }

    /** For a button of a menu. */
    public static ItemStack item(@Nullable Location target) {
        ItemStack compass = ItemStack.of(Material.COMPASS);
        if (target != null) point(compass, target);
        return compass;
    }
}
