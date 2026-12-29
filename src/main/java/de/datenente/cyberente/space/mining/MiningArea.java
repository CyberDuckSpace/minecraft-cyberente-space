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
package de.datenente.cyberente.space.mining;

import java.util.ArrayList;
import java.util.List;
import org.bukkit.block.BlockFace;
import org.bukkit.util.BlockVector;

/** The blocks around the one that is mined, in the plane of the side that was hit. */
final class MiningArea {

    private static final int CROSS = 5;
    private static final int SQUARE = 9;

    private MiningArea() {}

    /**
     * As steps from the block in the middle, without itself.
     *
     * @param blocks all together: from 5 on a cross, from 9 on 3x3
     */
    static List<BlockVector> around(BlockFace face, int blocks) {
        List<BlockVector> steps = new ArrayList<>();
        if (blocks < CROSS || !face.isCartesian()) return steps;
        for (int a = -1; a <= 1; a++) {
            for (int b = -1; b <= 1; b++) {
                boolean isCorner = a != 0 && b != 0;
                if (a == 0 && b == 0 || isCorner && blocks < SQUARE) continue;
                steps.add(
                        face.getModY() != 0
                                ? new BlockVector(a, 0, b)
                                : face.getModX() != 0 ? new BlockVector(0, a, b) : new BlockVector(a, b, 0));
            }
        }
        return steps;
    }
}
