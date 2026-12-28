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
import java.util.UUID;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jspecify.annotations.Nullable;

/**
 * An item on its way from a player into an offer. It is saved on the player, so in the same file as the inventory: either
 * the inventory has the item or the consignment. It is taken off only when the database has the offer, and handed in again
 * after a crash or without a database.
 *
 * @param id also of the offer, so there is never a second one
 * @param item as {@link StoredItems#write} makes it
 * @param kind the type of the item
 * @param search its names in small letters
 * @param base the station where the item goes if nobody buys it
 */
public record Consignment(
        UUID id,
        UUID seller,
        String sellerName,
        byte[] item,
        String kind,
        String search,
        int amount,
        long price,
        String base) {

    private static final NamespacedKey CONSIGNMENT = SpaceKeys.of("auction_consignment");
    private static final NamespacedKey ID = SpaceKeys.of("id");
    private static final NamespacedKey NAME = SpaceKeys.of("name");
    private static final NamespacedKey ITEM = SpaceKeys.of("item");
    private static final NamespacedKey PRICE = SpaceKeys.of("price");
    private static final NamespacedKey BASE = SpaceKeys.of("base");

    public static Consignment create(UUID seller, String sellerName, ItemStack item, long price, String base) {
        return of(UUID.randomUUID(), seller, sellerName, item, price, base);
    }

    private static Consignment of(UUID id, UUID seller, String sellerName, ItemStack item, long price, String base) {
        return new Consignment(
                id,
                seller,
                shortened(sellerName, SQLOffer.NAME_LENGTH),
                StoredItems.write(new ItemStack[] {item}),
                item.getType().getKey().asString(),
                shortened(ItemFacts.searchText(item), SQLOffer.SEARCH_LENGTH),
                item.getAmount(),
                price,
                base);
    }

    private static String shortened(String text, int length) {
        return text.length() > length ? text.substring(0, length) : text;
    }

    SQLOffer toRow() {
        SQLOffer row = new SQLOffer();
        row.setId(this.id.toString());
        row.setSeller(this.seller.toString());
        row.setSellerName(this.sellerName);
        row.setItem(this.item);
        row.setKind(this.kind);
        row.setSearch(this.search);
        row.setAmount(this.amount);
        row.setPrice(this.price);
        row.setBase(this.base);
        return row;
    }

    // region Saved on the player
    /** On the player's thread. */
    static @Nullable Consignment of(Player player) {
        PersistentDataContainer saved =
                player.getPersistentDataContainer().get(CONSIGNMENT, PersistentDataType.TAG_CONTAINER);
        if (saved == null) return null;
        String id = saved.get(ID, PersistentDataType.STRING);
        String name = saved.get(NAME, PersistentDataType.STRING);
        byte[] item = saved.get(ITEM, PersistentDataType.BYTE_ARRAY);
        Long price = saved.get(PRICE, PersistentDataType.LONG);
        String base = saved.get(BASE, PersistentDataType.STRING);
        if (id == null || name == null || item == null || price == null || base == null) return null;
        return of(
                UUID.fromString(id),
                player.getUniqueId(),
                name,
                StoredItems.list(item).getFirst(),
                price,
                base);
    }

    void save(Player player) {
        PersistentDataContainer data = player.getPersistentDataContainer();
        PersistentDataContainer saved = data.getAdapterContext().newPersistentDataContainer();
        saved.set(ID, PersistentDataType.STRING, this.id.toString());
        saved.set(NAME, PersistentDataType.STRING, this.sellerName);
        saved.set(ITEM, PersistentDataType.BYTE_ARRAY, this.item);
        saved.set(PRICE, PersistentDataType.LONG, this.price);
        saved.set(BASE, PersistentDataType.STRING, this.base);
        data.set(CONSIGNMENT, PersistentDataType.TAG_CONTAINER, saved);
    }

    /** Only this one. */
    void clear(Player player) {
        Consignment saved = of(player);
        if (saved != null && saved.id.equals(this.id))
            player.getPersistentDataContainer().remove(CONSIGNMENT);
    }
    // endregion
}
