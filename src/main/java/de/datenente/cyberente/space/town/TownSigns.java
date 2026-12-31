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
package de.datenente.cyberente.space.town;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.build.SignText;
import de.datenente.cyberente.space.moon.station.BlockPos;
import java.util.Map;
import org.bukkit.Chunk;
import org.bukkit.block.Sign;

/** Writes on the signs of the town while it is built. */
public final class TownSigns {

    private static final int CHUNK_MASK = 15;

    private final Messages messages;

    public TownSigns(Messages messages) {
        this.messages = messages;
    }

    /**
     * On the thread of the region.
     *
     * @param middle of the town
     * @param signs relative to it, with the keys of their texts
     */
    void write(Chunk chunk, BlockPos middle, Map<BlockPos, String> signs) {
        signs.forEach((relative, text) -> {
            BlockPos pos = relative.plus(middle);
            if (pos.x() >> 4 != chunk.getX() || pos.z() >> 4 != chunk.getZ()) return;
            if (chunk.getBlock(pos.x() & CHUNK_MASK, pos.y(), pos.z() & CHUNK_MASK)
                            .getState()
                    instanceof Sign sign) {
                SignText.write(sign, this.messages.lines(text));
            }
        });
    }
}
