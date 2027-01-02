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

import java.util.Objects;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * What a player wants to sell: a slot of his own inventory and what was in it when he chose it. The item stays there until
 * the {@link ConsignmentDesk} takes it. On the player's thread.
 *
 * @param slot without armor and the second hand
 * @param item a copy; empty if there was nothing
 */
record Choice(int slot, ItemStack item) {

    private static final int SLOTS = 36;

    Choice {
        if (!isPossible(slot)) throw new IllegalArgumentException("Not for sale: slot " + slot);
    }

    static boolean isPossible(int slot) {
        return slot >= 0 && slot < SLOTS;
    }

    static Choice of(Player player, int slot) {
        ItemStack item = player.getInventory().getItem(slot);
        return new Choice(slot, item == null ? ItemStack.empty() : item.clone());
    }

    static Choice ofHand(Player player) {
        return of(player, player.getInventory().getHeldItemSlot());
    }

    /** Whether exactly this is still there, the same amount, too. */
    boolean isStillThere(Player player) {
        return !this.item.isEmpty() && Objects.equals(player.getInventory().getItem(this.slot), this.item);
    }
}
