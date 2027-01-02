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
package de.datenente.cyberente.space.labels;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.bukkit.Chunk;
import org.bukkit.World;
import org.bukkit.block.Block;

/** A kind of blocks with a {@link Label}. */
public interface LabelSource {

    /** Where some can be, whatever stands there now. Others are found with {@link BlockFinder}. On the global region. */
    Collection<Block> places(World world);

    /** Those in a chunk that just came, if the source knows them; chests are looked at anyway. On its region. */
    default Collection<Block> in(Chunk chunk) {
        return List.of();
    }

    /** Empty if the block is none, or its feature is off. On the region of the block. */
    Optional<Label> label(Block block);
}
