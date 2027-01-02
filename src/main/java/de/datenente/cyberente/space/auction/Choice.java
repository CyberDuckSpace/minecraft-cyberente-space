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

import java.util.List;
import java.util.Objects;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * What a player wants to sell: a slot of his own inventory, what was in it when he chose it, and how many of that. All of it
 * stays there until the {@link ConsignmentDesk} takes it. On the player's thread.
 *
 * @param slot without armor and the second hand
 * @param item a copy; empty if there was nothing
 * @param amount the rest stays with him
 */
record Choice(int slot, ItemStack item, int amount) implements Entry {

    private static final int SLOTS = 36;

    Choice {
        if (!isPossible(slot)) throw new IllegalArgumentException("Not for sale: slot " + slot);
    }

    static boolean isPossible(int slot) {
        return slot >= 0 && slot < SLOTS;
    }

    /** Everything in the slot. */
    static Choice of(Player player, int slot) {
        ItemStack there = player.getInventory().getItem(slot);
        ItemStack item = there == null ? ItemStack.empty() : there.clone();
        return new Choice(slot, item, item.getAmount());
    }

    static Choice ofHand(Player player) {
        return of(player, player.getInventory().getHeldItemSlot());
    }

    @Override
    public Choice with(int other) {
        return new Choice(this.slot, this.item, other);
    }

    /** Whether exactly this is still there, also as many as there were. */
    boolean isStillThere(Player player) {
        return !this.item.isEmpty() && Objects.equals(player.getInventory().getItem(this.slot), this.item);
    }

    /** Whether all of them can be taken at once. */
    static boolean areStillThere(Player player, List<Choice> choices) {
        return choices.stream().map(Choice::slot).distinct().count() == choices.size()
                && choices.stream()
                        .allMatch(choice -> choice.isStillThere(player)
                                && choice.amount > 0
                                && choice.amount <= choice.item.getAmount());
    }

    /** Takes it out of the inventory; only if it {@link #isStillThere}. */
    void take(Player player) {
        int rest = this.item.getAmount() - this.amount;
        player.getInventory().setItem(this.slot, rest > 0 ? this.item.asQuantity(rest) : null);
    }
}
