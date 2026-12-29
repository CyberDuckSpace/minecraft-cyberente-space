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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.Collection;
import java.util.Map;
import java.util.Objects;
import java.util.WeakHashMap;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/** Items without a server: a kind and an amount. */
public final class TestItems {

    private static final int MAX_STACK = 64;

    private static final Map<ItemStack, String> KINDS = new WeakHashMap<>();

    private TestItems() {}

    public static ItemStack item(String kind, int amount) {
        ItemStack item = mock();
        KINDS.put(item, kind);
        when(item.getAmount()).thenReturn(amount);
        when(item.getMaxStackSize()).thenReturn(MAX_STACK);
        when(item.isSimilar(any())).thenAnswer(call -> kind.equals(KINDS.get(call.<ItemStack>getArgument(0))));
        when(item.asQuantity(anyInt())).thenAnswer(call -> item(kind, call.getArgument(0)));
        return item;
    }

    static Goods goods(String kind, int amount, int price) {
        return new Goods(new ShopOffer(kind, amount, price), item(kind, 1));
    }

    public static int count(String kind, Collection<? extends @Nullable ItemStack> items) {
        return items.stream()
                .filter(Objects::nonNull)
                .filter(item -> kind.equals(KINDS.get(item)))
                .mapToInt(ItemStack::getAmount)
                .sum();
    }

    public static int count(String kind, @Nullable ItemStack[] slots) {
        return count(kind, Arrays.asList(slots));
    }
}
