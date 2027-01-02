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
package de.datenente.cyberente.space.warps;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.missions.Planet;
import de.datenente.cyberente.warps.WarpGroup;
import org.bukkit.Material;

/** The groups of {@code /warp}: one for each planet with all that stands on it, and one for the worlds beside Space. */
public final class WarpGroups {

    private WarpGroups() {}

    public static WarpGroup of(Messages messages, Planet planet) {
        return new WarpGroup(planet.id(), messages.text(planet.nameKey()), icon(planet));
    }

    static WarpGroup worlds(Messages messages) {
        return new WarpGroup("worlds", messages.text("warp.group.worlds"), Material.FILLED_MAP);
    }

    private static Material icon(Planet planet) {
        return switch (planet) {
            case MOON -> Material.END_STONE;
            case MARS -> Material.RED_SANDSTONE;
            case EARTH -> Material.GRASS_BLOCK;
            case NETHER -> Material.NETHERRACK;
            case END -> Material.END_STONE_BRICKS;
            case VERDANIA -> Material.MOSS_BLOCK;
        };
    }
}
