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

import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.storage.StoredItems;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jspecify.annotations.Nullable;

/**
 * What a seller wants to have different in one of his offers: items taken out, items put in, another price. All of it
 * happens or nothing, and only if the offer is still as he has seen it.
 *
 * @param version of the offer he has seen, see {@link Offer#version}
 * @param kept how many of each stack of the offer stay in it, 0 for none
 * @param added from his inventory
 * @param base of the offer
 */
public record OfferChange(
        UUID id,
        UUID offer,
        int version,
        UUID seller,
        List<Integer> kept,
        List<ItemStack> added,
        long price,
        String base)
        implements Handover {

    private static final NamespacedKey CHANGE = SpaceKeys.of("auction_change");
    private static final NamespacedKey OFFER = SpaceKeys.of("offer");
    private static final NamespacedKey VERSION = SpaceKeys.of("version");
    private static final NamespacedKey KEPT = SpaceKeys.of("kept");
    private static final NamespacedKey ADDED = SpaceKeys.of("added");
    private static final NamespacedKey PRICE = SpaceKeys.of("price");
    private static final NamespacedKey BASE = SpaceKeys.of("base");

    public OfferChange {
        kept = List.copyOf(kept);
        added = List.copyOf(added);
    }

    public static OfferChange create(Offer offer, List<Integer> kept, List<ItemStack> added, long price) {
        return new OfferChange(
                UUID.randomUUID(), offer.id(), offer.version(), offer.seller(), kept, added, price, offer.base());
    }

    /** What the offer has afterwards, and what the seller gets back. Together it is all there was. */
    record Result(List<ItemStack> goods, List<ItemStack> takenOut) {}

    /** Whether it fits to an offer with these items. */
    boolean isPossibleFor(List<ItemStack> items) {
        if (this.kept.size() != items.size()) return false;
        long stacks = this.added.size();
        for (int i = 0; i < items.size(); i++) {
            int amount = this.kept.get(i);
            if (amount < 0 || amount > items.get(i).getAmount()) return false;
            if (amount > 0) stacks++;
        }
        return stacks > 0 && stacks <= Goods.MAX_STACKS;
    }

    /** @param items only if it {@link #isPossibleFor} them */
    Result applyTo(List<ItemStack> items) {
        List<ItemStack> goods = new ArrayList<>();
        List<ItemStack> takenOut = new ArrayList<>();
        for (int i = 0; i < items.size(); i++) {
            ItemStack item = items.get(i);
            int stays = this.kept.get(i);
            int goes = item.getAmount() - stays;
            if (stays > 0) goods.add(item.asQuantity(stays));
            if (goes > 0) takenOut.add(item.asQuantity(goes));
        }
        goods.addAll(this.added);
        return new Result(goods, takenOut);
    }

    // region Saved on the player
    /** On the player's thread. */
    static @Nullable OfferChange of(Player player) {
        PersistentDataContainer saved = Handover.saved(player, CHANGE);
        if (saved == null) return null;
        String id = saved.get(ID, PersistentDataType.STRING);
        String offer = saved.get(OFFER, PersistentDataType.STRING);
        Integer version = saved.get(VERSION, PersistentDataType.INTEGER);
        int[] kept = saved.get(KEPT, PersistentDataType.INTEGER_ARRAY);
        Long price = saved.get(PRICE, PersistentDataType.LONG);
        String base = saved.get(BASE, PersistentDataType.STRING);
        if (id == null || offer == null || version == null || kept == null || price == null || base == null) {
            return null;
        }
        return new OfferChange(
                UUID.fromString(id),
                UUID.fromString(offer),
                version,
                player.getUniqueId(),
                Arrays.stream(kept).boxed().toList(),
                StoredItems.list(saved.get(ADDED, PersistentDataType.BYTE_ARRAY)),
                price,
                base);
    }

    @Override
    public NamespacedKey key() {
        return CHANGE;
    }

    @Override
    public void write(PersistentDataContainer saved) {
        saved.set(OFFER, PersistentDataType.STRING, this.offer.toString());
        saved.set(VERSION, PersistentDataType.INTEGER, this.version);
        saved.set(
                KEPT,
                PersistentDataType.INTEGER_ARRAY,
                this.kept.stream().mapToInt(Integer::intValue).toArray());
        if (!this.added.isEmpty()) saved.set(ADDED, PersistentDataType.BYTE_ARRAY, Goods.bytes(this.added));
        saved.set(PRICE, PersistentDataType.LONG, this.price);
        saved.set(BASE, PersistentDataType.STRING, this.base);
    }
    // endregion
}
