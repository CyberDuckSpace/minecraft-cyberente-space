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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.block.BlockFace;
import org.junit.jupiter.api.Test;

class TextDataTest {

    private final TextData data =
            new TextData(UUID.randomUUID(), "Erika", "Dein Text", TextColor.WHITE, TextSize.MEDIUM, null);

    private Component shown(String typed) {
        return this.data.with(typed, TextColor.GOLD, TextSize.MEDIUM).shown();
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
                this.data
                        .with("x".repeat(500), TextColor.RED, TextSize.MEDIUM)
                        .text()
                        .length());
    }

    @Test
    void nothingIsNoText() {
        assertTrue(this.data.with("  ", TextColor.WHITE, TextSize.MEDIUM).isEmpty());
        assertTrue(this.data.with(" | ", TextColor.WHITE, TextSize.MEDIUM).isEmpty());
    }

    @Test
    void anUnknownColorIsWhite() {
        assertEquals(TextColor.WHITE, TextColor.of("plaid"));
        for (TextColor color : TextColor.values()) assertEquals(color, TextColor.of(color.id()));
    }

    /** Those from before sizes have none saved. */
    @Test
    void anUnknownSizeIsTheOneFromBefore() {
        assertEquals(TextSize.MEDIUM, TextSize.of(""));
        assertEquals(1, TextSize.MEDIUM.scale());
        for (TextSize size : TextSize.values()) assertEquals(size, TextSize.of(size.id()));
    }

    @Test
    void onlyTheSideOfABlockIsAWall() {
        assertEquals(BlockFace.WEST, TextData.wall("WEST"));
        for (String other : List.of("", "UP", "west", "NORTH_EAST")) assertNull(TextData.wall(other), other);
    }

    @Test
    void changingItLeavesItOnItsWall() {
        TextData wall = new TextData(
                UUID.randomUUID(), "Erika", "Dein Text", TextColor.WHITE, TextSize.MEDIUM, BlockFace.NORTH);
        TextData changed = wall.with("Neu", TextColor.RED, TextSize.BIG);
        assertEquals(BlockFace.NORTH, changed.wall());
        assertEquals(TextSize.BIG, changed.size());
    }

    @Test
    void thePlaceToClickFitsTheText() {
        assertEquals(1, this.data.clickWidth());
        assertEquals(0.6F, this.data.clickHeight());
        TextData big = this.data.with("1|2|3|4", TextColor.WHITE, TextSize.BIG);
        assertEquals(1.5F, big.clickWidth());
        assertEquals(2, big.clickHeight());
        // Otherwise it would reach into the room behind the wall
        TextData wall =
                new TextData(UUID.randomUUID(), "Erika", "Text", TextColor.WHITE, TextSize.BIG, BlockFace.NORTH);
        assertEquals(1, wall.clickWidth());
    }
}
