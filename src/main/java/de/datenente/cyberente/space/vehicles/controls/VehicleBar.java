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
package de.datenente.cyberente.space.vehicles.controls;

import java.util.List;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/**
 * Covers the hotbar of a driver with pictures of what their vehicle can do. Only their client sees them, the inventory
 * itself never changes: whatever happens, their items are still there. On the thread of the player.
 */
public interface VehicleBar {

    /** This many slots are covered; the last one of the hotbar stays the own item of the driver. */
    int SLOTS = VehicleInput.SLOTS.size();

    /**
     * @param name appears above the hotbar when the slot is chosen
     * @param needle where the needle of a compass points, null for everything else
     */
    record Picture(Material icon, Component name, @Nullable Location needle) {}

    /**
     * Shows the pictures or shows them again, for example after the client got the real items.
     *
     * @param pictures by slot, null for an empty one; what is missing at the end is empty, too
     * @param bedrock whether their client is Bedrock
     * @return false if this server cannot do it
     */
    boolean show(Player driver, List<@Nullable Picture> pictures, boolean bedrock);

    /** The driver hears that they have another tool. */
    void click(Player driver);

    /** The driver sees their own items again. */
    void hide(Player driver);
}
