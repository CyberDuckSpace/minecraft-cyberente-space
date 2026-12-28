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

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class ShopOfferTest {

    @Test
    void thePriceGrowsWithThePacks() {
        ShopOffer bread = new ShopOffer("bread", 16, 8);
        assertEquals(8, bread.price(1));
        assertEquals(64, bread.price(8));
        assertEquals(128, bread.amount(8));
        assertEquals(8_000_000L, new ShopOffer("bread", 1, 1_000_000).price(8));
    }

    @Test
    void thingsThatDoNotStackAreBoughtOneByOne() {
        assertEquals(List.of(1), new ShopOffer("ufo", 1, 300).packs(1));
    }

    /** More than an inventory holds could never be bought. */
    @Test
    void noChoiceIsLargerThanAnInventory() {
        assertEquals(List.of(1, 2, 4, 8), new ShopOffer("bread", 16, 8).packs(64));
        assertEquals(List.of(1, 2), new ShopOffer("bread", 1000, 8).packs(64));
        assertEquals(List.of(1, 2, 4), new ShopOffer("ender_pearl", 144, 8).packs(16));
        assertEquals(List.of(1), new ShopOffer("bread", 2304, 8).packs(64));
    }
}
