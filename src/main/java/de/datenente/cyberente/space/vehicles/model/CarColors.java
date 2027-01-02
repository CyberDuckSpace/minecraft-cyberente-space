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
package de.datenente.cyberente.space.vehicles.model;

import java.util.List;
import java.util.Map;
import org.bukkit.Material;

/**
 * The colours of all vehicles, one for each dye (English names, shown in German), and their blocks. The resource pack has the
 * same.
 */
public final class CarColors {

    public static final Map<String, Material> BLOCKS = Map.ofEntries(
            Map.entry("red", Material.RED_CONCRETE),
            Map.entry("blue", Material.BLUE_CONCRETE),
            Map.entry("light_blue", Material.LIGHT_BLUE_CONCRETE),
            Map.entry("green", Material.GREEN_CONCRETE),
            Map.entry("yellow", Material.YELLOW_CONCRETE),
            Map.entry("orange", Material.ORANGE_CONCRETE),
            Map.entry("purple", Material.PURPLE_CONCRETE),
            Map.entry("pink", Material.PINK_CONCRETE),
            Map.entry("black", Material.BLACK_CONCRETE),
            Map.entry("white", Material.WHITE_CONCRETE),
            Map.entry("gray", Material.GRAY_CONCRETE),
            Map.entry("cyan", Material.CYAN_CONCRETE),
            Map.entry("brown", Material.BROWN_CONCRETE),
            Map.entry("light_gray", Material.LIGHT_GRAY_CONCRETE),
            Map.entry("lime", Material.LIME_CONCRETE),
            Map.entry("magenta", Material.MAGENTA_CONCRETE));

    public static final String DEFAULT = "red";

    public static final List<String> NAMES = BLOCKS.keySet().stream().sorted().toList();

    /** Messages key prefix of the colour names: {@code menu.color.<name>}. */
    public static final String NAME_PREFIX = "menu.color.";

    private CarColors() {}
}
