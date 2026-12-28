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

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;

class ShopTillTest {

    private static final ItemStack BREAD = stack(1, 64);

    private static ItemStack stack(int amount, int size) {
        ItemStack stack = mock();
        when(stack.getAmount()).thenReturn(amount);
        when(stack.getMaxStackSize()).thenReturn(size);
        return stack;
    }

    private static ItemStack bread(int amount) {
        ItemStack stack = stack(amount, 64);
        when(stack.isSimilar(BREAD)).thenReturn(true);
        return stack;
    }

    @Test
    void emptySlotsHoldAWholeStack() {
        ItemStack[] slots = {null, stack(1, 1)};
        assertTrue(ShopTill.hasRoom(slots, BREAD, 64));
        assertFalse(ShopTill.hasRoom(slots, BREAD, 65));
    }

    @Test
    void startedStacksAreFilledUp() {
        ItemStack[] slots = {bread(60), bread(64), stack(1, 64)};
        assertTrue(ShopTill.hasRoom(slots, BREAD, 4));
        assertFalse(ShopTill.hasRoom(slots, BREAD, 5));
    }

    /** Admins can have stacks that are larger than allowed. */
    @Test
    void stacksThatAreTooLargeTakeNoRoomFromOthers() {
        assertTrue(ShopTill.hasRoom(new ItemStack[] {bread(99), null}, BREAD, 64));
        assertFalse(ShopTill.hasRoom(new ItemStack[] {bread(99)}, BREAD, 1));
    }
}
