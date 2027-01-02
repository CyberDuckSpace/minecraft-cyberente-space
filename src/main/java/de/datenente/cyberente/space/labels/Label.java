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
import de.datenente.cyberente.space.npc.PackPictures;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.block.BlockFace;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * What floats over a block that does something of ours: a text for everybody, and a marker for those whose pack has it.
 *
 * @param lines of the text, the marker is above them
 * @param marker null for none
 * @param model null if the block looks like itself
 * @param spot of the lowest line
 */
public record Label(
        Component text,
        int lines,
        @Nullable NpcMarker marker,
        @Nullable Model model,
        Location spot) {

    /**
     * What those with the pack see around the block.
     *
     * @param look its front is in the north
     * @param front where it looks here
     */
    public record Model(PackPictures.Picture look, BlockFace front) {

        /** From the spot of a label over the middle of this block. */
        Transformation place(Location block, Location spot) {
            Vector front = this.front.getDirection();
            // The game turns an item around before it turns the display: with no angle the front is in the south
            float angle = (float) Math.atan2(front.getX(), front.getZ());
            float down = (float) (block.getBlockY() + 0.5 - spot.getY());
            return new Transformation(
                    new Vector3f(0, down, 0), new AxisAngle4f(angle, 0, 1, 0), new Vector3f(1), new AxisAngle4f());
        }
    }

    /** From the bottom of a block. */
    static final double HEIGHT = 1.1;

    /** Over the middle of a single block. */
    public static Label over(Location block, Component text, int lines, NpcMarker marker) {
        return new Label(text, lines, marker, null, block.toBlockLocation().add(0.5, HEIGHT, 0.5));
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
