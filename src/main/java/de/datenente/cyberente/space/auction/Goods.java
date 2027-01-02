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

import de.datenente.cyberente.space.storage.StoredItems;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * What one offer sells for one price, and how the database finds it. From any thread.
 *
 * @param items at least one; nobody changes them any more
 */
public record Goods(List<ItemStack> items) {

    /** As many stacks as the window has places. */
    static final int MAX_STACKS = 9;

    /** Around each type in the database, so {@code minecraft:stone} is not found in {@code minecraft:stone_bricks}. */
    private static final String EDGE = "|";

    public Goods {
        items = List.copyOf(items);
        if (items.isEmpty() || items.size() > MAX_STACKS) {
            throw new IllegalArgumentException("Not an offer: " + items.size() + " stacks");
        }
    }

    /** @param saved as {@link #bytes} makes it, or one item from a version before packages */
    static Goods read(byte @Nullable [] saved) {
        return new Goods(StoredItems.list(saved));
    }

    static byte[] bytes(List<ItemStack> items) {
        return StoredItems.write(items.toArray(ItemStack[]::new));
    }

    byte[] bytes() {
        return bytes(this.items);
    }

    /** One stack, as all versions know it. */
    boolean isSingle() {
        return this.items.size() == 1;
    }

    void writeTo(SQLOffer row) {
        List<String> kinds = this.items.stream()
                .map(item -> item.getType().getKey().asString())
                .distinct()
                .toList();
        List<String> names = this.items.stream()
                .map(item -> shortened(ItemFacts.searchText(item), SQLOffer.SEARCH_LENGTH))
                .distinct()
                .toList();
        row.setItem(bytes());
        row.setAmount(this.items.stream().mapToInt(ItemStack::getAmount).sum());
        row.setKind(kinds.getFirst());
        row.setKinds(kinds.size() == 1 ? null : kinds.stream().collect(Collectors.joining(EDGE, EDGE, EDGE)));
        row.setSearch(names.getFirst());
        row.setNames(names.size() == 1 ? null : String.join("\n", names));
    }

    /** How a type stands in {@link SQLOffer#getKinds}. */
    static String edged(String kind) {
        return EDGE + kind + EDGE;
    }

    /** @param kind the first type; {@code kinds} all, null if there is no other */
    static List<String> kinds(String kind, @Nullable String kinds) {
        if (kinds == null) return List.of(kind);
        return Stream.of(kinds.split("\\" + EDGE)).filter(one -> !one.isEmpty()).toList();
    }

    static String shortened(String text, int length) {
        return text.length() > length ? text.substring(0, length) : text;
    }
}
