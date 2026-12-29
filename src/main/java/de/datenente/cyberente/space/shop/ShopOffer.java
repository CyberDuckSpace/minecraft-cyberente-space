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

import java.util.List;
import java.util.stream.IntStream;
import org.jspecify.annotations.Nullable;

/**
 * Something the shop sells or buys.
 *
 * @param item id as in {@code /cyberente give}, or the name of an item of Minecraft
 * @param amount how many of it one pack has
 * @param price of one pack in space coins
 * @param without only sold as long as this other item does not exist, because its feature is off; null for always
 */
record ShopOffer(
        String item, int amount, int price, @Nullable String without) {

    private static final String GAME = "minecraft:";

    /** How many packs can be bought with one click. */
    private static final int[] PACKS = {1, 2, 4, 8};

    /** Slots of an inventory without armor and off hand. */
    static final int SLOTS = 36;

    ShopOffer(String item, int amount, int price) {
        this(item, amount, price, null);
    }

    /** The numbers of packs to choose from; only one of things that do not stack. */
    List<Integer> packs(int stackSize) {
        if (stackSize == 1) return List.of(1);
        return IntStream.of(PACKS)
                .filter(packs -> packs == 1 || amount(packs) <= SLOTS * stackSize)
                .boxed()
                .toList();
    }

    /** Whether this is the item with that name, with or without the namespace of the game. */
    boolean isFor(String id) {
        return plain(this.item).equals(plain(id));
    }

    static String plain(String id) {
        return id.startsWith(GAME) ? id.substring(GAME.length()) : id;
    }

    int amount(int packs) {
        return Math.multiplyExact(this.amount, packs);
    }

    long price(int packs) {
        return (long) this.price * packs;
    }
}
