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
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Stream;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jspecify.annotations.Nullable;

/**
 * Items on their way from a player into a new offer.
 *
 * @param id also of the offer, so there is never a second one
 * @param base the station where the items go if nobody buys them
 */
public record Consignment(UUID id, UUID seller, String sellerName, Goods goods, long price, String base)
        implements Handover {

    private static final NamespacedKey SINGLE = SpaceKeys.of("auction_consignment");

    /** Versions before packages would only take the first stack out of it. They do not know this key and leave it alone. */
    private static final NamespacedKey PACKAGE = SpaceKeys.of("auction_package");

    private static final NamespacedKey NAME = SpaceKeys.of("name");
    private static final NamespacedKey ITEM = SpaceKeys.of("item");
    private static final NamespacedKey PRICE = SpaceKeys.of("price");
    private static final NamespacedKey BASE = SpaceKeys.of("base");

    public static Consignment create(UUID seller, String sellerName, List<ItemStack> items, long price, String base) {
        return new Consignment(
                UUID.randomUUID(),
                seller,
                Goods.shortened(sellerName, SQLOffer.NAME_LENGTH),
                new Goods(items),
                price,
                base);
    }

    SQLOffer toRow() {
        SQLOffer row = new SQLOffer();
        row.setId(this.id.toString());
        row.setSeller(this.seller.toString());
        row.setSellerName(this.sellerName);
        this.goods.writeTo(row);
        row.setPrice(this.price);
        row.setBase(this.base);
        return row;
    }

    // region Saved on the player
    /** On the player's thread. */
    static @Nullable Consignment of(Player player) {
        PersistentDataContainer saved = Stream.of(SINGLE, PACKAGE)
                .map(key -> Handover.saved(player, key))
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
        if (saved == null) return null;
        String id = saved.get(ID, PersistentDataType.STRING);
        String name = saved.get(NAME, PersistentDataType.STRING);
        byte[] items = saved.get(ITEM, PersistentDataType.BYTE_ARRAY);
        Long price = saved.get(PRICE, PersistentDataType.LONG);
        String base = saved.get(BASE, PersistentDataType.STRING);
        if (id == null || name == null || items == null || price == null || base == null) return null;
        return new Consignment(
                UUID.fromString(id), player.getUniqueId(), name, new Goods(StoredItems.list(items)), price, base);
    }

    @Override
    public NamespacedKey key() {
        return this.goods.isSingle() ? SINGLE : PACKAGE;
    }

    @Override
    public void write(PersistentDataContainer saved) {
        saved.set(NAME, PersistentDataType.STRING, this.sellerName);
        saved.set(ITEM, PersistentDataType.BYTE_ARRAY, this.goods.bytes());
        saved.set(PRICE, PersistentDataType.LONG, this.price);
        saved.set(BASE, PersistentDataType.STRING, this.base);
    }
    // endregion
}
