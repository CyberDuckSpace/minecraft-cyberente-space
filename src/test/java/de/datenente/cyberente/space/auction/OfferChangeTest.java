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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Collections;
import java.util.List;
import java.util.UUID;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;

/** What is in an offer after a change and what comes out of it: together always all there was. */
class OfferChangeTest {

    private static final List<ItemStack> OFFER = List.of(stack(3), stack(2), stack(64));

    private static ItemStack stack(int amount) {
        ItemStack item = mock();
        when(item.getAmount()).thenReturn(amount);
        when(item.asQuantity(anyInt())).thenAnswer(call -> stack(call.getArgument(0)));
        return item;
    }

    private static OfferChange change(List<Integer> kept, ItemStack... added) {
        UUID id = new UUID(0, 1);
        return new OfferChange(id, id, 0, id, kept, List.of(added), 200, "minecraft:moon");
    }

    private static List<Integer> amounts(List<ItemStack> items) {
        return items.stream().map(ItemStack::getAmount).toList();
    }

    @Test
    void takesOutAndPutsIn() {
        OfferChange change = change(List.of(3, 0, 10), stack(7));
        assertTrue(change.isPossibleFor(OFFER));
        OfferChange.Result result = change.applyTo(OFFER);
        assertEquals(List.of(3, 10, 7), amounts(result.goods()));
        assertEquals(List.of(2, 54), amounts(result.takenOut()));
    }

    @Test
    void onlyAnotherPriceTakesNothingOut() {
        OfferChange.Result result = change(List.of(3, 2, 64)).applyTo(OFFER);
        assertEquals(List.of(3, 2, 64), amounts(result.goods()));
        assertEquals(List.of(), result.takenOut());
    }

    @Test
    void nothingIsMadeFromNothing() {
        assertFalse(change(List.of(4, 2, 64)).isPossibleFor(OFFER));
        assertFalse(change(List.of(-1, 2, 64)).isPossibleFor(OFFER));
        assertFalse(change(List.of(3, 2)).isPossibleFor(OFFER));
        assertFalse(change(List.of(3, 2, 64, 1)).isPossibleFor(OFFER));
    }

    @Test
    void anOfferIsNeverEmptyOrTooLarge() {
        assertFalse(change(List.of(0, 0, 0)).isPossibleFor(OFFER));
        ItemStack[] more = Collections.nCopies(Goods.MAX_STACKS - 2, stack(1)).toArray(ItemStack[]::new);
        assertFalse(change(List.of(3, 2, 64), more).isPossibleFor(OFFER));
        assertTrue(change(List.of(3, 0, 64), more).isPossibleFor(OFFER));
    }
}
