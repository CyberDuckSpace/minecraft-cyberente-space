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

import de.datenente.cyberente.space.SpaceKeys;
import java.util.List;
import java.util.UUID;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jspecify.annotations.Nullable;

/**
 * Something a player wants and has not got yet. It is saved on the player, so in the same file as the items: either the
 * order is there or the items are.
 *
 * @param id makes the payment happen only once
 * @param item one of it
 * @param price for all of it
 * @param handedIn items paid besides the money; they come back if the money is not enough
 */
record ShopOrder(UUID id, ItemStack item, int amount, long price, List<ItemStack> handedIn) {

    private static final NamespacedKey ID = SpaceKeys.of("id");
    private static final NamespacedKey ITEM = SpaceKeys.of("item");
    private static final NamespacedKey AMOUNT = SpaceKeys.of("amount");
    private static final NamespacedKey PRICE = SpaceKeys.of("price");
    private static final NamespacedKey HANDED_IN = SpaceKeys.of("handed_in");

    // region Saved on the player
    /** @param key where a counter saves its orders */
    static @Nullable ShopOrder of(Player player, NamespacedKey key) {
        PersistentDataContainer order = player.getPersistentDataContainer().get(key, PersistentDataType.TAG_CONTAINER);
        if (order == null) return null;
        String id = order.get(ID, PersistentDataType.STRING);
        byte[] item = order.get(ITEM, PersistentDataType.BYTE_ARRAY);
        Integer amount = order.get(AMOUNT, PersistentDataType.INTEGER);
        Long price = order.get(PRICE, PersistentDataType.LONG);
        if (id == null || item == null || amount == null || price == null) return null;
        byte[] handedIn = order.get(HANDED_IN, PersistentDataType.BYTE_ARRAY);
        return new ShopOrder(
                UUID.fromString(id),
                ItemStack.deserializeBytes(item),
                amount,
                price,
                handedIn == null ? List.of() : List.of(ItemStack.deserializeItemsFromBytes(handedIn)));
    }

    void save(Player player, NamespacedKey key) {
        PersistentDataContainer data = player.getPersistentDataContainer();
        PersistentDataContainer order = data.getAdapterContext().newPersistentDataContainer();
        order.set(ID, PersistentDataType.STRING, this.id.toString());
        order.set(ITEM, PersistentDataType.BYTE_ARRAY, this.item.serializeAsBytes());
        order.set(AMOUNT, PersistentDataType.INTEGER, this.amount);
        order.set(PRICE, PersistentDataType.LONG, this.price);
        if (!this.handedIn.isEmpty()) {
            order.set(HANDED_IN, PersistentDataType.BYTE_ARRAY, ItemStack.serializeItemsAsBytes(this.handedIn));
        }
        data.set(key, PersistentDataType.TAG_CONTAINER, order);
    }

    static void clear(Player player, NamespacedKey key) {
        player.getPersistentDataContainer().remove(key);
    }
    // endregion
}
