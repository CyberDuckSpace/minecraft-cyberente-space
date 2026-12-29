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
package de.datenente.cyberente.space.upgrades;

import io.papermc.paper.persistence.PersistentDataContainerView;
import org.bukkit.NamespacedKey;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

/**
 * Where {@link Levels} are saved in the PersistentDataContainer of an item or a ship.
 *
 * @param single the number from before each value had a level of its own; it stays there
 * @param values the text with the others
 */
public record LevelTag(NamespacedKey single, NamespacedKey values) {

    /** What cannot be read counts as nothing. */
    public Levels read(PersistentDataContainerView data) {
        int before = data.has(this.single, PersistentDataType.INTEGER)
                ? data.getOrDefault(this.single, PersistentDataType.INTEGER, 0)
                : 0;
        String text = data.has(this.values, PersistentDataType.STRING)
                ? data.getOrDefault(this.values, PersistentDataType.STRING, "")
                : "";
        return Levels.read(before, text);
    }

    /** False if there is something else in its place, that {@link #write} would overwrite. */
    public boolean isReadable(PersistentDataContainerView data) {
        return (!data.has(this.single) || data.has(this.single, PersistentDataType.INTEGER))
                && (!data.has(this.values) || data.has(this.values, PersistentDataType.STRING));
    }

    /** Without levels nothing is written, so items without any stay as they are and stack. */
    public void write(PersistentDataContainer data, Levels levels) {
        if (levels.single() > 0) data.set(this.single, PersistentDataType.INTEGER, levels.single());
        String text = levels.text();
        if (!text.isEmpty()) data.set(this.values, PersistentDataType.STRING, text);
    }
}
