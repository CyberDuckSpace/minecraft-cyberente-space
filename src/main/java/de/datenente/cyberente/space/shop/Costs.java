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

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * What one of each item costs at least if everything for it comes from the shop, also when it is crafted. Whoever buys an
 * item for as much or more gives money away for nothing.
 */
final class Costs {

    /** Items can be made from each other in circles, that must end. */
    private static final int MAX_ROUNDS = 50;

    /** Prices of parts are fractions. */
    private static final double ROUNDING_ERROR = 1e-6;

    /**
     * A recipe.
     *
     * @param ingredients for each place the items that fit
     */
    record Crafting(String result, int amount, List<Set<String>> ingredients) {}

    private final Map<String, Double> costs = new HashMap<>();

    /** @param sold everything the shop sells, wherever */
    Costs(List<ShopOffer> sold, List<Crafting> recipes) {
        for (ShopOffer offer : sold) lower(ShopOffer.plain(offer.item()), (double) offer.price() / offer.amount());
        boolean changed = true;
        for (int round = 0; changed && round < MAX_ROUNDS; round++) {
            changed = false;
            for (Crafting recipe : recipes) changed |= lower(recipe.result(), cost(recipe) / recipe.amount());
        }
    }

    private boolean lower(String item, double cost) {
        // Endless if something for it cannot be bought
        if (cost >= of(item) - ROUNDING_ERROR) return false;
        this.costs.put(item, cost);
        return true;
    }

    private double cost(Crafting recipe) {
        return recipe.ingredients().stream()
                .mapToDouble(
                        choice -> choice.stream().mapToDouble(this::of).min().orElse(Double.POSITIVE_INFINITY))
                .sum();
    }

    /** Endless for what the shop does not sell. */
    double of(String item) {
        return this.costs.getOrDefault(ShopOffer.plain(item), Double.POSITIVE_INFINITY);
    }

    /** Whether the shop pays less for it than it costs. */
    boolean isSafe(ShopOffer purchase) {
        return (double) purchase.price() / purchase.amount() < of(purchase.item()) - ROUNDING_ERROR;
    }
}
