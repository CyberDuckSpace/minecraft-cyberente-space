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
package de.datenente.cyberente.space.shop;

import static de.datenente.cyberente.space.shop.TestItems.count;
import static de.datenente.cyberente.space.shop.TestItems.goods;
import static de.datenente.cyberente.space.shop.TestItems.item;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;

class QuoteTest {

    private static final List<Goods> BOUGHT = List.of(goods("wheat", 8, 1), goods("diamond", 1, 8));

    @Test
    void onlyWholePacksAreSoldAndTheRestStays() {
        ItemStack[] tray = {item("wheat", 5), null, item("sword", 1), item("wheat", 14), item("diamond", 2)};
        Quote quote = Quote.of(tray, BOUGHT, 200);
        assertEquals(2 + 16, quote.total());
        assertEquals(16 + 2, quote.amount());
        assertFalse(quote.isLimited());

        List<ItemStack> sold = quote.takeFrom(tray);
        assertEquals(16, count("wheat", sold));
        assertEquals(3, count("wheat", tray));
        assertEquals(2, count("diamond", sold));
        assertEquals(0, count("diamond", tray));
        assertEquals(1, count("sword", tray));
    }

    @Test
    void noMoreIsSoldThanTheDayAllows() {
        ItemStack[] tray = {item("diamond", 10)};
        Quote quote = Quote.of(tray, BOUGHT, 20);
        assertEquals(16, quote.total());
        assertTrue(quote.isLimited());
        quote.takeFrom(tray);
        assertEquals(8, count("diamond", tray));

        Quote nothing = Quote.of(tray, BOUGHT, -5);
        assertEquals(0, nothing.total());
        assertTrue(nothing.isLimited());
    }

    @Test
    void whatIsNotThereCannotBeTaken() {
        Quote quote = Quote.of(new ItemStack[] {item("diamond", 3)}, BOUGHT, 200);
        assertThrows(IllegalStateException.class, () -> quote.takeFrom(new ItemStack[] {item("diamond", 2)}));
    }
}
