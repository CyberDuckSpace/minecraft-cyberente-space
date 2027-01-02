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
package de.datenente.cyberente.space;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.bukkit.Chunk;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

/**
 * Remembers which blocks are something special although the game has no place for that in them. Their places are saved in the
 * chunk, so they stay with the world. A place can be out of date: something else may stand there by now. All of it on the
 * region of the block.
 */
public final class MarkedBlocks {

    private final NamespacedKey key;

    /** @param name of the mark on the chunks */
    public MarkedBlocks(String name) {
        this.key = SpaceKeys.of(name);
    }

    public boolean has(Block block) {
        return in(block.getChunk()).contains(place(block));
    }

    /** All places in a chunk, see {@link #place}. */
    public Set<Integer> in(Chunk chunk) {
        int[] saved = chunk.getPersistentDataContainer().get(this.key, PersistentDataType.INTEGER_ARRAY);
        Set<Integer> places = new HashSet<>();
        if (saved != null) for (int place : saved) places.add(place);
        return places;
    }

    /** All of them in a chunk. */
    public List<Block> blocks(Chunk chunk) {
        return in(chunk).stream()
                .map(place -> chunk.getBlock(place >> 4 & 15, place >> 8, place & 15))
                .toList();
    }

    public void add(Block block) {
        Set<Integer> places = in(block.getChunk());
        if (places.add(place(block))) save(block.getChunk(), places);
    }

    public void remove(Block block) {
        Set<Integer> places = in(block.getChunk());
        if (places.remove(place(block))) save(block.getChunk(), places);
    }

    private void save(Chunk chunk, Set<Integer> places) {
        PersistentDataContainer data = chunk.getPersistentDataContainer();
        if (places.isEmpty()) data.remove(this.key);
        else {
            data.set(
                    this.key,
                    PersistentDataType.INTEGER_ARRAY,
                    places.stream().mapToInt(Integer::intValue).toArray());
        }
    }

    private static int place(Block block) {
        return place(block.getX(), block.getY(), block.getZ());
    }

    /** A block in its chunk as one number. */
    public static int place(int x, int y, int z) {
        return y << 8 | (x & 15) << 4 | z & 15;
    }
}
