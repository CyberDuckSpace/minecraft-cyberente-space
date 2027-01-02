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

import java.util.Random;
import java.util.function.Supplier;
import org.bukkit.Material;
import org.bukkit.block.data.BlockData;

/**
 * How one ore lies in the ground of a planet.
 *
 * @param block the ore as it lies there; only asked once there is a server
 * @param veins in each chunk
 * @param size most blocks of a vein
 * @param minY the lowest start of a vein
 * @param maxY the first height above all starts
 */
public record OreLayer(
        Material material, Supplier<BlockData> block, int veins, int size, int minY, int maxY, Spread spread) {

    /** Where between both heights the veins are. */
    public enum Spread {
        EVEN {
            @Override
            int height(Random random, int range) {
                return random.nextInt(range);
            }
        },
        /** The deeper, the more: most of them are near the lowest height, almost none near the highest. */
        DEEP {
            @Override
            int height(Random random, int range) {
                return Math.min(random.nextInt(range), random.nextInt(range));
            }
        };

        /** Above the lowest height. */
        abstract int height(Random random, int range);
    }

    /** An ore of the game. */
    public static OreLayer of(Material ore, int veins, int size, int minY, int maxY, Spread spread) {
        return new OreLayer(ore, ore::createBlockData, veins, size, minY, maxY, spread);
    }

    /** One that only this planet has. */
    public static OreLayer of(PlanetOre ore, int veins, int size, int minY, int maxY, Spread spread) {
        return new OreLayer(ore.material(), ore::block, veins, size, minY, maxY, spread);
    }

    int startY(Random random) {
        return this.minY + this.spread.height(random, this.maxY - this.minY);
    }
}
