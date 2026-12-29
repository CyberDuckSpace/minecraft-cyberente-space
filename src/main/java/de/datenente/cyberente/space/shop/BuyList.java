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

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;
import org.bukkit.Bukkit;
import org.bukkit.inventory.ItemStack;

/** What the shop buys. Nothing until the prices are checked, when all plugins have added their items and recipes. */
final class BuyList {

    private final ShopItems items;
    private volatile List<ShopGroup> groups = List.of();

    BuyList(ShopItems items) {
        this.items = items;
    }

    /** Leaves out what would make money out of nothing. On the global region. */
    void check(ShopCatalog catalog, Logger logger) {
        List<ShopOffer> sold = catalog.groups().stream()
                .flatMap(group -> group.offers().stream())
                .toList();
        List<ShopOffer> bought = catalog.buyer().groups().stream()
                .flatMap(group -> group.offers().stream())
                .toList();
        Recipes recipes = new Recipes(this.items.own(sold, bought));
        Costs costs = new Costs(sold, recipes.read(Bukkit.recipeIterator()));
        this.groups = safe(catalog.buyer().groups(), costs, logger);
    }

    static List<ShopGroup> safe(List<ShopGroup> groups, Costs costs, Logger logger) {
        return groups.stream()
                .map(group -> new ShopGroup(
                        group.name(),
                        group.icon(),
                        group.offers().stream()
                                .filter(offer -> isSafe(offer, costs, logger))
                                .toList(),
                        group.stations()))
                .toList();
    }

    private static boolean isSafe(ShopOffer offer, Costs costs, Logger logger) {
        if (costs.isSafe(offer)) return true;
        logger.warning(
                ShopConfig.FILE_NAME + ": \"" + offer.item() + "\" is not bought: the price in \"purchases\" has to"
                        + " be lower than what the item or everything for it costs in the shop");
        return false;
    }

    List<ShopGroup> groups() {
        return this.groups;
    }

    /** What can be sold there now, everything once. What is switched off is left out. */
    List<Goods> at(Counter counter) {
        List<Goods> all = new ArrayList<>();
        for (ShopGroup group : this.groups) {
            if (!counter.has(group)) continue;
            for (Goods goods : this.items.goods(group)) {
                ItemStack item = goods.item();
                if (all.stream().noneMatch(other -> other.isSame(item))) all.add(goods);
            }
        }
        return List.copyOf(all);
    }
}
