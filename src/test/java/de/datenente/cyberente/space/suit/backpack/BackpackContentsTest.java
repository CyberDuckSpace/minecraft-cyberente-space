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
package de.datenente.cyberente.space.suit.backpack;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;

class BackpackContentsTest {

    private static final int STACK_BYTES = 10 * 1024;

    private static ItemStack stack(Material type, int amount) {
        ItemStack stack = mock();
        when(stack.getType()).thenReturn(type);
        when(stack.getAmount()).thenReturn(amount);
        when(stack.isSimilar(any())).thenAnswer(call -> {
            ItemStack other = call.getArgument(0);
            return other != null && other.getType() == type;
        });
        when(stack.asQuantity(anyInt())).thenAnswer(call -> stack(type, call.getArgument(0)));
        return stack;
    }

    private static int size(@Nullable ItemStack[] items) {
        return STACK_BYTES * (int) Arrays.stream(items).filter(Objects::nonNull).count();
    }

    private static List<String> texts(List<ItemStack> items) {
        return items.stream()
                .map(item -> item.getAmount() + " " + item.getType())
                .toList();
    }

    @Test
    void everyLevelIsOneRowMore() {
        assertEquals(
                List.of(9, 18, 27),
                List.of(1, 2, 3).stream().map(BackpackContents::slots).toList());
    }

    @Test
    void whatIsNotAllowedComesOut() {
        @Nullable ItemStack[] items = {stack(Material.BREAD, 1), stack(Material.SHULKER_BOX, 1), null};
        List<ItemStack> evicted = BackpackContents.evict(
                items, new ItemStack[3], item -> item.getType() != Material.SHULKER_BOX, any -> 0);
        assertEquals(List.of("1 SHULKER_BOX"), texts(evicted));
        assertNull(items[1]);
    }

    /** What was in it stays; the new things have to go. */
    @Test
    void tooMuchComesOutAgainUntilItFits() {
        ItemStack old = stack(Material.BREAD, 1);
        @Nullable ItemStack[] items = {
            old, stack(Material.STONE, 1), stack(Material.DIRT, 1), stack(Material.SAND, 1), stack(Material.CLAY, 1)
        };
        List<ItemStack> evicted = BackpackContents.evict(
                items, new ItemStack[] {old, null, null, null, null}, item -> true, BackpackContentsTest::size);
        assertEquals(List.of("1 STONE", "1 DIRT"), texts(evicted));
        assertTrue(size(items) <= BackpackContents.MAX_SIZE);
        assertEquals(old, items[0]);
    }

    @Test
    void onlyTheDifferenceIsAdded() {
        @Nullable ItemStack[] before = {stack(Material.BREAD, 10), null, stack(Material.STONE, 5)};
        @Nullable ItemStack[] after = {null, stack(Material.BREAD, 4), stack(Material.BREAD, 10)};
        assertEquals(List.of("4 BREAD"), texts(BackpackContents.added(before, after)));
        assertEquals(List.of("5 STONE"), texts(BackpackContents.added(after, before)));
        assertEquals(List.of(), BackpackContents.added(before, before));
    }
}
