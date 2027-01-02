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
package de.datenente.cyberente.space.mars;

import de.datenente.cyberente.space.ores.OreLayer;
import de.datenente.cyberente.space.ores.OreLayer.Spread;
import de.datenente.cyberente.space.ores.OrePopulator;
import de.datenente.cyberente.space.ores.PlanetOre;
import java.util.List;
import org.bukkit.Material;

/**
 * The ores in the sandstone of Mars, above all iron. Its ground is lower than that of the moon. What is worth more lies deeper;
 * of the others some can be seen from outside.
 */
public final class MarsOrePopulator extends OrePopulator {

    private static final List<OreLayer> ORES = List.of(
            OreLayer.of(Material.COAL_ORE, 14, 10, -40, 40, Spread.EVEN),
            OreLayer.of(Material.COPPER_ORE, 18, 10, -50, 40, Spread.EVEN),
            OreLayer.of(Material.IRON_ORE, 36, 9, -58, 40, Spread.EVEN),
            OreLayer.of(Material.NETHER_QUARTZ_ORE, 12, 8, -50, 30, Spread.EVEN),
            OreLayer.of(Material.GOLD_ORE, 14, 8, -58, 10, Spread.DEEP),
            OreLayer.of(Material.REDSTONE_ORE, 16, 8, -58, 0, Spread.DEEP),
            OreLayer.of(Material.LAPIS_ORE, 9, 7, -58, 0, Spread.DEEP),
            OreLayer.of(Material.DIAMOND_ORE, 8, 6, -58, -10, Spread.DEEP),
            OreLayer.of(Material.EMERALD_ORE, 5, 4, -58, 0, Spread.DEEP),
            OreLayer.of(PlanetOre.MARS_ORE, 28, 6, -58, 40, Spread.DEEP));

    public MarsOrePopulator() {
        super(Material.RED_SANDSTONE, ORES);
    }
}
