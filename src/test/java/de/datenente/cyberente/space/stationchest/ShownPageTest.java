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
package de.datenente.cyberente.space.stationchest;

import static de.datenente.cyberente.space.shop.TestItems.count;
import static de.datenente.cyberente.space.shop.TestItems.item;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.datenente.cyberente.space.stationchest.ChestOrder.Kind;
import java.util.UUID;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;

class ShownPageTest {

    private static final PageKey PAGE = new PageKey("minecraft:moon", 1);
    private static final String DIAMOND = "diamond";

    private final ShownPage page = new ShownPage(view(1, item(DIAMOND, 10), null));

    private static ChestView view(long version, @Nullable ItemStack... items) {
        return new ChestView(version, items);
    }

    private static ChestOrder order(Kind kind, int amount) {
        return new ChestOrder(UUID.randomUUID(), "space", PAGE, kind, 0, item(DIAMOND, amount));
    }

    private int diamonds() {
        return count(DIAMOND, new ItemStack[] {this.page.item(0), this.page.item(1)});
    }

    @Test
    void theOrderIsSeenAtOnce() {
        ChestOrder put = order(Kind.PUT, 60);
        this.page.expect(put);
        assertEquals(70, diamonds());
        this.page.news(view(2, item(DIAMOND, 64), item(DIAMOND, 6)));
        this.page.answered(put.id());
        assertEquals(70, diamonds());
        this.page.expect(order(Kind.TAKE, 4));
        assertEquals(66, diamonds());
    }

    /** The order was refused, or nobody knows what has become of it. */
    @Test
    void withoutNewsTheOldContentIsBack() {
        for (Kind kind : Kind.values()) {
            ChestOrder order = order(kind, 10);
            this.page.expect(order);
            assertTrue(this.page.isExpecting());
            this.page.answered(order.id());
            assertFalse(this.page.isExpecting());
            assertEquals(10, diamonds());
        }
    }

    /** They come before the answer and have the order in them already. */
    @Test
    void newsDoNotCountTheOrderTwice() {
        ChestOrder put = order(Kind.PUT, 5);
        this.page.expect(put);
        this.page.news(view(2, item(DIAMOND, 15), null));
        assertEquals(15, diamonds());
        assertEquals(2, this.page.version());
        this.page.answered(put.id());
        assertEquals(15, diamonds());
    }

    @Test
    void anotherOrderDoesNotEndIt() {
        this.page.expect(order(Kind.TAKE, 10));
        this.page.answered(UUID.randomUUID());
        assertTrue(this.page.isExpecting());
        assertEquals(0, diamonds());
    }
}
