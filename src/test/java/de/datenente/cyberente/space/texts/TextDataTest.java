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
package de.datenente.cyberente.space.texts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.junit.jupiter.api.Test;

class TextDataTest {

    private final TextData data = new TextData(UUID.randomUUID(), "Erika", "Dein Text", TextColor.WHITE);

    private Component shown(String typed) {
        return this.data.with(typed, TextColor.GOLD).shown();
    }

    private static Component gold(String text) {
        return Component.text(text, NamedTextColor.GOLD);
    }

    @Test
    void aStrokeBeginsANewLine() {
        assertEquals(gold("Mein Haus\nKomm rein"), shown("Mein Haus | Komm rein"));
        assertEquals(gold("1\n2\n3\n4"), shown("1|2|3|4|5"), "no tower of text");
    }

    /** Nobody gets clicks, other formats or hidden letters into the world. */
    @Test
    void formatsStayLetters() {
        assertEquals(gold("<click:run_command:/op>a"), shown("<click:run_command:/op>a"));
        assertEquals(gold("cRot"), shown("\u00A7cRot\u0007"));
    }

    @Test
    void itIsNeverTooLong() {
        assertEquals(
                TextData.MAX_LENGTH,
                this.data.with("x".repeat(500), TextColor.RED).text().length());
    }

    @Test
    void nothingIsNoText() {
        assertTrue(this.data.with("  ", TextColor.WHITE).isEmpty());
        assertTrue(this.data.with(" | ", TextColor.WHITE).isEmpty());
    }

    @Test
    void anUnknownColorIsWhite() {
        assertEquals(TextColor.WHITE, TextColor.of("plaid"));
        for (TextColor color : TextColor.values()) assertEquals(color, TextColor.of(color.id()));
    }
}
