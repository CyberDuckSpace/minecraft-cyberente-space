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

import java.util.List;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** A group of vehicles in {@code /vehicle give} and {@code /vehicle model}. A new one is one more entry in the {@link VehicleCatalog}. */
interface VehicleCategory {

    /** The word in the commands. */
    String id();

    String nameKey();

    /** Its picture in a menu made of a chest. */
    Material icon();

    /** Whether these vehicles are switched on. */
    boolean isOn();

    /** The words of the models that are switched on. */
    List<String> models();

    /** The words of all models: the suggestions stay the same while the server runs. */
    default List<String> words() {
        return models();
    }

    String name(String model);

    long maxSpeedKmh(Player player, String model);

    int places(String model);

    /** One vehicle for this player. */
    ItemStack item(Player receiver, String model);

    /** What players without special rights get when they ask for one. On the thread of the player. */
    void fetch(Player player, String model);

    /** The models in the chat. */
    void list(Player player);

    /** {@code /vehicle model}. On the thread of the player. */
    void choose(Player player, String model);
}
