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
import java.util.UUID;
import net.kyori.adventure.text.Component;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * A player who sells something. Items that are neither in the inventory nor in the world are saved on the player, so there
 * is no moment in which a crash would lose or double one. Only on the player's thread.
 */
interface Seller {

    UUID id();

    /** The worlds that share the inventory the player has now: items must not get into another one. */
    String group();

    @Nullable SaleOrder order();

    /** @param order null once it is over */
    void setOrder(@Nullable SaleOrder order);

    /** These are waiting for the player from now on, until {@link #handBack}. */
    void keep(String group, List<ItemStack> items);

    /**
     * Puts what is waiting into the inventory it belongs to, as far as there is room.
     *
     * @return how many items there was no room for; those of other worlds do not count
     */
    int handBack();

    /** Writes inventory and all of this to the disk. */
    void save();

    void tell(Component text);
}
