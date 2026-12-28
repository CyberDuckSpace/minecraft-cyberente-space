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
import java.util.stream.Stream;
import org.bukkit.Material;

/** Everything a driver can do besides steering: its place on Bedrock, its word for {@code /vehicle} and its looks. */
enum VehicleAction {
    BEAM(VehicleSlot.BEAM, "beam", "ship.tool.beam", Material.BEACON, false),
    ROCKET(VehicleSlot.BEAM, "rocket", "ship.tool.rocket", Material.FIREWORK_ROCKET, false),
    FLASH(VehicleSlot.MAIN, "flash", "ship.tool.flash", Material.LIGHTNING_ROD, false),
    LASER(VehicleSlot.MAIN, "laser", "ship.tool.laser", Material.BLAZE_ROD, false),
    BOXES(VehicleSlot.MAIN, "animals", "ship.tool.animal-boxes", Material.LEAD, false),
    BITE(VehicleSlot.MAIN, "bite", "vehicle.tool.bite", Material.IRON_SWORD, false),
    HOLD(VehicleSlot.MAIN, "cargo", "ship.tool.hold", Material.CHEST, true),
    LET_DOWN(VehicleSlot.ANIMALS, "animals", "ship.tool.animals", Material.LEAD, false),
    HORN(VehicleSlot.HORN, "honk", "ship.tool.horn", Material.GOAT_HORN, false),
    FLY(VehicleSlot.MENU, "fly", "ship.tool.menu", Material.COMPASS, true);

    private final VehicleSlot slot;
    private final String word;
    private final String nameKey;
    private final Material icon;
    private final boolean opensWindow;

    VehicleAction(VehicleSlot slot, String word, String nameKey, Material icon, boolean opensWindow) {
        this.slot = slot;
        this.word = word;
        this.nameKey = nameKey;
        this.icon = icon;
        this.opensWindow = opensWindow;
    }

    /** The words for {@code /vehicle}. */
    static List<String> words() {
        return Stream.of(values()).map(VehicleAction::word).distinct().toList();
    }

    VehicleSlot slot() {
        return this.slot;
    }

    /** One word can mean different actions, but not in the same vehicle. */
    String word() {
        return this.word;
    }

    /** The key of its name above the hotbar; {0} is a count. */
    String nameKey() {
        return this.nameKey;
    }

    Material icon() {
        return this.icon;
    }

    /** Something else is open afterwards, so the menu does not come back. */
    boolean opensWindow() {
        return this.opensWindow;
    }
}
