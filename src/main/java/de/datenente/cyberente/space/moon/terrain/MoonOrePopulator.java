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
package de.datenente.cyberente.space.moon.terrain;

import de.datenente.cyberente.space.ores.OreLayer;
import de.datenente.cyberente.space.ores.OreLayer.Spread;
import de.datenente.cyberente.space.ores.OrePopulator;
import de.datenente.cyberente.space.ores.PlanetOre;
import java.util.List;
import org.bukkit.Material;

/** The ores in the deepslate of the moon: what is worth more lies deeper. */
public class MoonOrePopulator extends OrePopulator {

    private static final List<OreLayer> ORES = List.of(
            OreLayer.of(Material.DEEPSLATE_COAL_ORE, 30, 12, 0, 110, Spread.EVEN),
            OreLayer.of(Material.DEEPSLATE_COPPER_ORE, 26, 10, -16, 96, Spread.EVEN),
            OreLayer.of(Material.DEEPSLATE_IRON_ORE, 36, 9, -56, 100, Spread.EVEN),
            OreLayer.of(Material.DEEPSLATE_GOLD_ORE, 16, 8, -56, 56, Spread.DEEP),
            OreLayer.of(Material.DEEPSLATE_REDSTONE_ORE, 18, 8, -56, 48, Spread.DEEP),
            OreLayer.of(Material.DEEPSLATE_LAPIS_ORE, 12, 7, -56, 64, Spread.DEEP),
            OreLayer.of(Material.DEEPSLATE_DIAMOND_ORE, 9, 6, -56, 32, Spread.DEEP),
            OreLayer.of(Material.DEEPSLATE_EMERALD_ORE, 6, 4, -56, 90, Spread.DEEP),
            OreLayer.of(PlanetOre.MOON_CRYSTAL, 20, 5, -56, 90, Spread.DEEP));

    public MoonOrePopulator() {
        super(Material.DEEPSLATE, ORES);
    }
}
