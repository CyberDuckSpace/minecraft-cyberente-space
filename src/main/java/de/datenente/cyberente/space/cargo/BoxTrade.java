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
package de.datenente.cyberente.space.cargo;

import de.datenente.cyberente.space.freight.BoxPlace;
import de.datenente.cyberente.space.freight.BoxSize;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * A cargo box that is becoming a box or an item. It is saved on the player until both sides know.
 *
 * @param id new for every try
 * @param group the worlds of the inventory the item is from or goes to
 * @param box the box to pack; for a new one the same as {@code id}
 * @param place where a new one comes; null when packing
 */
record BoxTrade(
        UUID id,
        String group,
        UUID box,
        BoxSize size,
        @Nullable BoxPlace place) {

    static BoxTrade placing(String group, BoxSize size, BoxPlace place) {
        UUID id = UUID.randomUUID();
        return new BoxTrade(id, group, id, size, place);
    }

    static BoxTrade packing(String group, UUID box, BoxSize size) {
        return new BoxTrade(UUID.randomUUID(), group, box, size, null);
    }

    boolean isPlacing() {
        return this.place != null;
    }
}
