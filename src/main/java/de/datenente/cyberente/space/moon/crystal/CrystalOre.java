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
package de.datenente.cyberente.space.moon.crystal;

import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.MultipleFacing;

/**
 * The ore block of the moon crystals. The game has no free blocks, so it is a mushroom stem without bark on any side: the
 * resource pack (from 3.0.11) gives only this state the look of an ore. Block updates only take bark away, so the
 * state is stable.
 */
public final class CrystalOre {

    public static final Material MATERIAL = Material.MUSHROOM_STEM;

    private CrystalOre() {}

    public static BlockData create() {
        MultipleFacing stem = (MultipleFacing) MATERIAL.createBlockData();
        for (BlockFace face : stem.getAllowedFaces()) stem.setFace(face, false);
        return stem;
    }

    static boolean isOre(Block block) {
        return block.getType() == MATERIAL && isOre(block.getBlockData());
    }

    static boolean isOre(BlockData data) {
        return data.getMaterial() == MATERIAL
                && data instanceof MultipleFacing stem
                && stem.getFaces().isEmpty();
    }
}
