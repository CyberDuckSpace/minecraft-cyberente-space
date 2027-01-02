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

import de.datenente.cyberente.space.npc.NpcMarker;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;

/**
 * What floats over a block that does something of ours: a text for everybody, and a marker for those whose pack has it.
 *
 * @param lines of the text, the marker is above them
 * @param spot of the lowest line
 */
public record Label(Component text, int lines, NpcMarker marker, Location spot) {

    /** From the bottom of a block. */
    static final double HEIGHT = 1.1;

    /** Over the middle of a single block. */
    public static Label over(Location block, Component text, int lines, NpcMarker marker) {
        return new Label(text, lines, marker, block.toBlockLocation().add(0.5, HEIGHT, 0.5));
    }

    /** Small enough for the wall behind a chest and the chests beside it. */
    static final float SCALE = 0.7F;

    private static final double LINE = 0.25 * SCALE;
    private static final double HALF_MARKER = 0.36;

    /** Of the middle of the marker, above the spot. */
    double markerHeight() {
        return this.lines * LINE + HALF_MARKER;
    }
}
