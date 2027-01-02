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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.junit.jupiter.api.Test;

class WallTextTest {

    private static final int LINE = 200;

    private static WallText.Size size(String text) {
        return WallText.Size.of(Component.text(text), LINE);
    }

    @Test
    void theWidestLineCounts() {
        assertEquals(size("Spielecke").width(), size("Spielecke\nda").width());
        assertEquals(0.25, size("Bank").height(), 1e-9);
        assertEquals(0.75, size("a\n\nb").height(), 1e-9);
    }

    @Test
    void boldLettersAreWider() {
        Component bold = Component.text()
                .append(Component.text("Bank", null, TextDecoration.BOLD))
                .build();
        assertEquals(
                size("Bank").width() + 4 * 0.025, WallText.Size.of(bold, LINE).width(), 1e-9);
    }

    @Test
    void longLinesAreBroken() {
        WallText.Size size = size("x".repeat(100));
        assertEquals((LINE + 2) * 0.025, size.width(), 1e-9);
        assertEquals(3 * 0.25, size.height(), 1e-9);
    }

    /** Whatever players type. */
    @Test
    void unknownLettersHaveAWidth() {
        assertTrue(size("\uD83E\uDD86").width() > size("i").width());
    }

    @Test
    void itIsAsLargeAsTheWallAllows() {
        WallText.Size size = new WallText.Size(2, 0.5);
        assertEquals(1.5F, size.scaleFor(3, 1, 2));
        assertEquals(1F, size.scaleFor(9, 0.5, 2));
        assertEquals(2F, size.scaleFor(9, 9, 2));
    }
}
