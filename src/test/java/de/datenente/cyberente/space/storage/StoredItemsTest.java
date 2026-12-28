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
package de.datenente.cyberente.space.storage;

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
import org.junit.jupiter.api.Test;

class StoredItemsTest {

    private static ItemStack stack(Material type, int amount) {
        ItemStack stack = mock();
        when(stack.getType()).thenReturn(type);
        when(stack.getAmount()).thenReturn(amount);
        when(stack.isEmpty()).thenReturn(amount <= 0);
        when(stack.getMaxStackSize()).thenReturn(type == Material.SHIELD ? 1 : 64);
        when(stack.isSimilar(any())).thenAnswer(call -> ((ItemStack) call.getArgument(0)).getType() == type);
        when(stack.asQuantity(anyInt())).thenAnswer(call -> stack(type, call.getArgument(0)));
        return stack;
    }

    private static int count(List<ItemStack> items, Material type) {
        return items.stream()
                .filter(Objects::nonNull)
                .filter(item -> item.getType() == type)
                .mapToInt(ItemStack::getAmount)
                .sum();
    }

    @Test
    void startedStacksAreFilledBeforeEmptySlots() {
        ItemStack[] slots = {null, stack(Material.BREAD, 60), null};
        List<ItemStack> rest = StoredItems.fill(slots, List.of(stack(Material.BREAD, 10)));
        assertTrue(rest.isEmpty());
        assertEquals(64, slots[1].getAmount());
        assertEquals(6, slots[0].getAmount());
        assertNull(slots[2]);
    }

    @Test
    void nothingIsLostOrMadeWhenItGetsFull() {
        ItemStack[] slots = {stack(Material.STONE, 64), stack(Material.BREAD, 1), null, stack(Material.AIR, 0)};
        List<ItemStack> rest = StoredItems.fill(
                slots, List.of(stack(Material.BREAD, 64), stack(Material.SHIELD, 3), stack(Material.BREAD, 64)));
        for (Material type : List.of(Material.BREAD, Material.SHIELD, Material.STONE)) {
            int before = type == Material.BREAD ? 129 : type == Material.SHIELD ? 3 : 64;
            assertEquals(before, count(Arrays.asList(slots), type) + count(rest, type), type.name());
        }
        for (ItemStack slot : slots) assertTrue(slot.getAmount() <= slot.getMaxStackSize());
    }

    /** Admins can have them. */
    @Test
    void stacksThatAreTooLargeStayAsTheyAre() {
        ItemStack[] slots = {stack(Material.BREAD, 99)};
        List<ItemStack> rest = StoredItems.fill(slots, List.of(stack(Material.BREAD, 1)));
        assertEquals(99, slots[0].getAmount());
        assertEquals(1, count(rest, Material.BREAD));
    }

    @Test
    void onlyUsedSlotsCount() {
        assertEquals(1, StoredItems.stacks(new ItemStack[] {null, stack(Material.AIR, 0), stack(Material.BREAD, 5)}));
    }
}
