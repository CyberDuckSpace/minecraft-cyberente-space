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

/** Everything a pilot can do besides steering: its place on Bedrock, its word for {@code /vehicle} and its looks. */
enum ShipAction {
    BEAM(ShipSlot.BEAM, "beam", "ship.tool.beam", Material.BEACON, false),
    FLASH(ShipSlot.MAIN, "flash", "ship.tool.flash", Material.LIGHTNING_ROD, false),
    LASER(ShipSlot.MAIN, "laser", "ship.tool.laser", Material.BLAZE_ROD, false),
    BOXES(ShipSlot.MAIN, "animals", "ship.tool.boxes", Material.LEAD, false),
    HOLD(ShipSlot.MAIN, "cargo", "ship.tool.hold", Material.CHEST, true),
    LET_DOWN(ShipSlot.ANIMALS, "animals", "ship.tool.animals", Material.LEAD, false),
    HORN(ShipSlot.HORN, "honk", "ship.tool.horn", Material.GOAT_HORN, false),
    FLY(ShipSlot.MENU, "fly", "ship.tool.menu", Material.COMPASS, true);

    private final ShipSlot slot;
    private final String word;
    private final String nameKey;
    private final Material icon;
    private final boolean opensWindow;

    ShipAction(ShipSlot slot, String word, String nameKey, Material icon, boolean opensWindow) {
        this.slot = slot;
        this.word = word;
        this.nameKey = nameKey;
        this.icon = icon;
        this.opensWindow = opensWindow;
    }

    /** The words for {@code /vehicle}. */
    static List<String> words() {
        return Stream.of(values()).map(ShipAction::word).distinct().toList();
    }

    ShipSlot slot() {
        return this.slot;
    }

    /** One word can mean different actions, but not in the same ship. */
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
