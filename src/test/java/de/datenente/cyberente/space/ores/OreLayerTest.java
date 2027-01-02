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
package de.datenente.cyberente.space.ores;

import static org.junit.jupiter.api.Assertions.assertTrue;

import de.datenente.cyberente.space.mars.MarsGround;
import de.datenente.cyberente.space.mars.MarsOrePopulator;
import de.datenente.cyberente.space.moon.terrain.MoonGround;
import de.datenente.cyberente.space.moon.terrain.MoonOrePopulator;
import de.datenente.cyberente.space.ores.OreLayer.Spread;
import java.util.Random;
import java.util.stream.IntStream;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

class OreLayerTest {

    private static final int TRIES = 20_000;

    /** Otherwise a station, a mission or a meteorite would take an ore for something that players have built. */
    @Test
    void allOresBelongToTheGround() {
        assertTrue(new MoonOrePopulator().layers().stream().allMatch(ore -> MoonGround.isNatural(ore.material())));
        assertTrue(new MarsOrePopulator().layers().stream().allMatch(ore -> MarsGround.isNatural(ore.material())));
    }

    @Test
    void veinsStartBetweenTheirHeights() {
        for (Spread spread : Spread.values()) {
            int[] heights = heights(spread);
            assertTrue(IntStream.of(heights).allMatch(y -> y >= -50 && y < 50), spread + " leaves its heights");
        }
    }

    @Test
    void deeperIsMore() {
        long deep = IntStream.of(heights(Spread.DEEP)).filter(y -> y < 0).count();
        assertTrue(deep > TRIES * 0.7 && deep < TRIES * 0.8, deep + " of " + TRIES + " in the lower half");
    }

    private static int[] heights(Spread spread) {
        Random random = new Random(7);
        OreLayer layer = OreLayer.of(Material.IRON_ORE, 1, 1, -50, 50, spread);
        return IntStream.range(0, TRIES).map(vein -> layer.startY(random)).toArray();
    }
}
