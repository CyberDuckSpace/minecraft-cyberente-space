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
package de.datenente.cyberente.space.auction;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class OfferKindTest {

    private static final String BREAD = "minecraft:bread";
    private static final String APPLE = "minecraft:apple";

    @Test
    void aPackageCountsForEachOfItsKinds() {
        List<OfferKind> kinds = OfferKind.of(List.of(
                new OfferKind.Group(APPLE, null, 1, 50),
                new OfferKind.Group(BREAD, null, 2, 30),
                new OfferKind.Group(BREAD, Goods.edged(BREAD) + "minecraft:apple|", 1, 20)));
        assertEquals(List.of(new OfferKind(BREAD, 3, 20), new OfferKind(APPLE, 2, 20)), kinds);
    }

    @Test
    void offersFromBeforePackagesHaveOneKind() {
        assertEquals(List.of(BREAD), Goods.kinds(BREAD, null));
    }
}
