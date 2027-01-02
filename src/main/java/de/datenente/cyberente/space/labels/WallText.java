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

import java.util.Arrays;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.ComponentIteratorType;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Color;
import org.bukkit.entity.Display;
import org.bukkit.entity.TextDisplay;
import org.bukkit.map.MinecraftFont;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

/** Glowing text that lies flat on a wall, and how much room a text needs. */
public final class WallText {

    /** From the wall, so that the two do not flicker. */
    public static final double GAP = 0.05;

    /** Dark, as on a screen: light letters can also be read on a white wall. */
    private static final Color PANEL = Color.fromARGB(0xD0101820);

    /** In blocks, at the normal size. */
    private static final double PIXEL = 0.025;

    private static final int LINE_PIXELS = 10;

    /** A letter the font of the server does not know. */
    private static final int WIDE_LETTER = 9;

    private WallText() {}

    /** The room a text needs at the normal size, in blocks. */
    public record Size(double width, double height) {

        /**
         * @param text with {@code \n} between its lines
         * @param lineWidth in pixels; the game breaks longer lines
         */
        public static Size of(Component text, int lineWidth) {
            boolean isBold = false;
            for (Component part : text.iterable(ComponentIteratorType.DEPTH_FIRST))
                isBold |= part.hasDecoration(TextDecoration.BOLD);
            int letter = isBold ? 1 : 0;
            int[] lines = Arrays.stream(PlainTextComponentSerializer.plainText()
                            .serialize(text)
                            .split("\n", -1))
                    .mapToInt(line -> pixels(line) + letter * line.length())
                    .toArray();
            int widest = Math.min(lineWidth, Arrays.stream(lines).max().orElse(0));
            int count = Arrays.stream(lines)
                    .map(pixels -> Math.max(1, Math.ceilDiv(pixels, lineWidth)))
                    .sum();
            // The panel is one pixel wider on both sides
            return new Size((widest + 2) * PIXEL, count * LINE_PIXELS * PIXEL);
        }

        /** How many times larger it can be in this much room, but not larger than {@code most}. */
        public float scaleFor(double width, double height, double most) {
            return (float) Math.min(most, Math.min(width / this.width, height / this.height));
        }
    }

    private static int pixels(String line) {
        return line.codePoints()
                .map(letter -> {
                    String one = Character.toString(letter);
                    return MinecraftFont.Font.isValid(one) ? MinecraftFont.Font.getWidth(one) + 1 : WIDE_LETTER;
                })
                .sum();
    }

    /** It looks to where the display is turned. */
    public static void lay(TextDisplay display) {
        display.setBillboard(Display.Billboard.FIXED);
        display.setBrightness(new Display.Brightness(15, 15));
        display.setBackgroundColor(PANEL);
    }

    /** @param up the lower edge of the text above the place of the display, in blocks */
    public static void scale(TextDisplay display, float scale, float up) {
        display.setTransformation(
                new Transformation(new Vector3f(0, up, 0), new AxisAngle4f(), new Vector3f(scale), new AxisAngle4f()));
    }
}
