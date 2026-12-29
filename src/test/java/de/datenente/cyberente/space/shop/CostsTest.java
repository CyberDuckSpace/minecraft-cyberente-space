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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.datenente.cyberente.space.shop.Costs.Crafting;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;

class CostsTest {

    private static final double DELTA = 1e-6;

    private static Crafting recipe(String result, int amount, String... ingredients) {
        return new Crafting(
                result, amount, List.of(ingredients).stream().map(Set::of).toList());
    }

    @Test
    void craftingCountsWithTheCheapestIngredients() {
        Costs costs = new Costs(
                List.of(new ShopOffer("minecraft:iron_ingot", 8, 16), new ShopOffer("stick", 1, 1)),
                List.of(
                        new Crafting("block", 1, List.of(Set.of("iron_ingot", "gold_ingot"), Set.of("iron_ingot"))),
                        recipe("tool", 1, "block", "stick"),
                        recipe("jewel", 1, "gold_ingot")));
        assertEquals(2, costs.of("iron_ingot"), DELTA);
        assertEquals(4, costs.of("block"), DELTA);
        assertEquals(5, costs.of("tool"), DELTA);
        assertEquals(Double.POSITIVE_INFINITY, costs.of("jewel"));
    }

    /** Ingot to block and back. */
    @Test
    void circlesEnd() {
        Costs costs = new Costs(
                List.of(new ShopOffer("block", 1, 9)),
                List.of(
                        recipe("ingot", 9, "block"),
                        new Crafting("block", 1, Collections.nCopies(9, Set.of("ingot")))));
        assertEquals(1, costs.of("ingot"), DELTA);
        assertEquals(9, costs.of("block"), DELTA);
    }

    @Test
    void onlyWhatCostsMoreIsBought() {
        Costs costs = new Costs(List.of(new ShopOffer("wheat", 16, 4)), List.of(recipe("bread", 1, "wheat", "wheat")));
        assertTrue(costs.isSafe(new ShopOffer("wheat", 8, 1)));
        assertFalse(costs.isSafe(new ShopOffer("wheat", 4, 1)), "the same is not less");
        assertFalse(costs.isSafe(new ShopOffer("minecraft:wheat", 4, 1)));
        assertFalse(costs.isSafe(new ShopOffer("bread", 1, 1)), "crafted");
        assertTrue(costs.isSafe(new ShopOffer("diamond", 1, 100)), "not for sale");

        ShopGroup group = new ShopGroup(
                "Test",
                "paper",
                List.of(new ShopOffer("bread", 1, 1), new ShopOffer("wheat", 8, 1)),
                Set.of(ShopStation.MOON));
        Logger logger = Logger.getAnonymousLogger();
        logger.setUseParentHandlers(false);
        ShopGroup bought = BuyList.safe(List.of(group), costs, logger).getFirst();
        assertEquals(List.of(new ShopOffer("wheat", 8, 1)), bought.offers());
        assertEquals(Set.of(ShopStation.MOON), bought.stations());
    }
}
