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
import java.util.stream.Stream;
import org.bukkit.Material;

/** Everything a driver can do besides steering: its word for {@code /vehicle} and its looks. */
public enum VehicleAction {
    BEAM("beam", "ship.tool.beam", "controls.action.beam", Material.BEACON, false),
    ROCKET("rocket", "ship.tool.rocket", "controls.action.rocket", Material.FIREWORK_ROCKET, false),
    FLASH("flash", "ship.tool.flash", "controls.action.flash", Material.LIGHTNING_ROD, false),
    LASER("laser", "ship.tool.laser", "controls.action.laser", Material.BLAZE_ROD, false),
    BOXES("animals", "ship.tool.take-animals", "controls.action.take-animals", Material.LEAD, false),
    BITE("bite", "vehicle.tool.bite", "controls.action.bite", Material.IRON_SWORD, false),
    HOLD("cargo", "ship.tool.hold", "controls.action.hold", Material.CHEST, true),
    LET_DOWN("animals", "ship.tool.animals", "controls.action.animals", Material.LEAD, false),
    /** Whoever hangs in the beam comes a bit closer or goes further away. */
    BEAM_UP("up", "ship.tool.beam-up", "ship.tool.beam-up", Material.LIGHT_BLUE_CANDLE, false),
    BEAM_DOWN("down", "ship.tool.beam-down", "ship.tool.beam-down", Material.BLUE_CANDLE, false),
    HORN("honk", "ship.tool.horn", "controls.action.horn", Material.GOAT_HORN, false),
    FLY("fly", "vehicle.tool.trip", "controls.action.fly", Material.COMPASS, true),
    /** Where to go without leaving this world, for vehicles that cannot {@link #FLY}. {@code /bases} does it as a command. */
    WAY("way", "vehicle.tool.trip", "controls.action.fly", Material.COMPASS, true),
    MENU("menu", "vehicle.tool.menu", "controls.action.menu", Material.WRITABLE_BOOK, true),
    /** Only as long as there is somewhere to land. With the menu closed again, the pilot can press a key to break it off. */
    PARK("park", "vehicle.tool.park", "vehicle.tool.park", Material.HEAVY_WEIGHTED_PRESSURE_PLATE, true),
    /** The next tool in the bar, for a key instead of the mouse wheel. Only Java has a tool in the hand. */
    NEXT("next", "controls.action.next", "controls.action.next", Material.REPEATER, false);

    private final String word;
    private final String nameKey;
    private final String shortKey;
    private final Material icon;
    private final boolean opensWindow;

    VehicleAction(String word, String nameKey, String shortKey, Material icon, boolean opensWindow) {
        this.word = word;
        this.nameKey = nameKey;
        this.shortKey = shortKey;
        this.icon = icon;
        this.opensWindow = opensWindow;
    }

    /** The words for {@code /vehicle}. */
    public static List<String> words() {
        return Stream.of(values())
                .filter(action -> action != NEXT && action != WAY && action != PARK)
                .map(VehicleAction::word)
                .distinct()
                .toList();
    }

    /** One word can mean different actions, but not in the same vehicle. */
    public String word() {
        return this.word;
    }

    /** The key of its usual name; {0} is a count. */
    public String nameKey() {
        return this.nameKey;
    }

    /** The key of its name without a count, for choosing it. */
    String shortKey() {
        return this.shortKey;
    }

    /** A key that is held does it only once. */
    public boolean isOncePerPress() {
        return this.opensWindow || this == NEXT;
    }

    /** Whether it is only there as long as somebody hangs in the beam. */
    public boolean isForHanging() {
        return this == BEAM_UP || this == BEAM_DOWN;
    }

    /** Whether its picture is a compass that shows the way. */
    public boolean isCompass() {
        return this == FLY || this == WAY;
    }

    public Material icon() {
        return this.icon;
    }

    /** The menu does not come back afterwards, mostly as something else is open. */
    public boolean opensWindow() {
        return this.opensWindow;
    }
}
