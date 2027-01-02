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

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.IntStream;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * An offer a player is still working on in the {@link SellWindow}. It never changes, each step makes a new one.
 *
 * @param offer what he is changing; null for a new offer
 * @param entries in the order of the places, at most {@link Goods#MAX_STACKS}
 * @param selected the one whose amount he can change, 0 if there is none
 * @param price {@link #NO_PRICE} until he has typed one
 * @param back shows what was there before the window
 */
record SellDraft(@Nullable Offer offer, List<Entry> entries, int selected, long price, Consumer<Player> back) {

    static final long NO_PRICE = 0;

    SellDraft {
        entries = List.copyOf(entries);
    }

    static SellDraft empty(Consumer<Player> back) {
        return new SellDraft(null, List.of(), 0, NO_PRICE, back);
    }

    /** Everything as it is now. */
    static SellDraft of(Offer offer, Consumer<Player> back) {
        List<Entry> entries = IntStream.range(0, offer.items().size())
                .<Entry>mapToObj(index -> {
                    ItemStack item = offer.items().get(index);
                    return new Kept(index, item, item.getAmount());
                })
                .toList();
        return new SellDraft(offer, entries, 0, offer.price(), back);
    }

    // region Changes
    private SellDraft with(List<Entry> others, int other) {
        return new SellDraft(this.offer, others, other, this.price, this.back);
    }

    /** Puts it in and selects it. What was chosen from the same slot before and is still the same keeps its amount. */
    SellDraft with(Choice choice) {
        List<Entry> others = new ArrayList<>(this.entries);
        int place = placeOf(choice.slot());
        if (place < 0) {
            others.add(choice);
            return with(others, others.size() - 1);
        }
        if (!others.get(place).item().equals(choice.item())) others.set(place, choice);
        return with(others, place);
    }

    /** Nothing happens if there is none. */
    SellDraft select(int place) {
        return place < this.entries.size() ? with(this.entries, place) : this;
    }

    /** More or less of the selected one, as far as it goes. */
    SellDraft add(int amount) {
        if (isEmpty()) return this;
        Entry entry = this.entries.get(this.selected);
        List<Entry> others = new ArrayList<>(this.entries);
        others.set(this.selected, entry.with(Math.clamp((long) entry.amount() + amount, 1, entry.max())));
        return with(others, this.selected);
    }

    /** Without the selected one. */
    SellDraft remove() {
        if (isEmpty()) return this;
        List<Entry> others = new ArrayList<>(this.entries);
        others.remove(this.selected);
        return with(others, Math.clamp(this.selected, 0, Math.max(0, others.size() - 1)));
    }

    /** Without everything that is not in the inventory any more. */
    SellDraft withoutMissing(Player player) {
        List<Entry> there = this.entries.stream()
                .filter(entry -> !(entry instanceof Choice choice) || choice.isStillThere(player))
                .toList();
        return there.size() == this.entries.size() ? this : with(there, Math.max(0, there.size() - 1));
    }

    SellDraft withPrice(long other) {
        return new SellDraft(this.offer, this.entries, this.selected, other, this.back);
    }
    // endregion

    // region What is in it
    boolean hasPrice() {
        return this.price != NO_PRICE;
    }

    boolean isEmpty() {
        return this.entries.isEmpty();
    }

    /** Whether there is room for this slot of the inventory. */
    boolean hasPlaceFor(int slot) {
        return this.entries.size() < Goods.MAX_STACKS || placeOf(slot) >= 0;
    }

    private int placeOf(int slot) {
        return IntStream.range(0, this.entries.size())
                .filter(place -> this.entries.get(place) instanceof Choice choice && choice.slot() == slot)
                .findFirst()
                .orElse(-1);
    }

    /** What would be for sale. */
    List<ItemStack> items() {
        return this.entries.stream().map(Entry::picked).toList();
    }

    /** What comes from the inventory. */
    List<Choice> choices() {
        return this.entries.stream()
                .filter(Choice.class::isInstance)
                .map(Choice.class::cast)
                .toList();
    }

    /** See {@link OfferChange#kept}. */
    List<Integer> kept() {
        int[] kept = new int[this.offer == null ? 0 : this.offer.items().size()];
        for (Entry entry : this.entries) {
            if (entry instanceof Kept one) kept[one.index()] = one.amount();
        }
        return IntStream.of(kept).boxed().toList();
    }

    /** Whether something comes out of the offer. */
    boolean takesOut() {
        return this.offer != null
                && !kept().equals(this.offer.items().stream()
                        .map(ItemStack::getAmount)
                        .toList());
    }

    /** Whether it is different from the offer. */
    boolean isChanged() {
        return this.offer == null
                || this.price != this.offer.price()
                || !choices().isEmpty()
                || takesOut();
    }
    // endregion
}
