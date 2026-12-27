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
import org.bukkit.Material;
import org.bukkit.block.data.BlockData;
import org.bukkit.generator.LimitedRegion;

/** Puts ore veins into new chunks. */
public final class OreVeins {

    private OreVeins() {}

    /**
     * A random walk from the start block.
     *
     * @param rock only this is replaced, so nothing built is touched
     */
    public static void vein(
            LimitedRegion region,
            Random random,
            BlockData ore,
            Material rock,
            int size,
            int startX,
            int startY,
            int startZ) {
        int x = startX;
        int y = startY;
        int z = startZ;
        for (int step = 0; step < size; step++) {
            if (region.isInRegion(x, y, z) && region.getType(x, y, z) == rock) region.setBlockData(x, y, z, ore);
            int direction = random.nextBoolean() ? 1 : -1;
            switch (random.nextInt(3)) {
                case 0 -> x += direction;
                case 1 -> y += direction;
                default -> z += direction;
            }
        }
    }
}
