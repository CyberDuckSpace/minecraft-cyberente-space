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

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.waiting.GroupItems;
import de.datenente.cyberente.space.waiting.WaitingItems;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jspecify.annotations.Nullable;

/** A {@link Seller} on this server. What waits for him is in the data of the player, next to the inventory. */
final class PlayerSeller implements Seller {

    private static final NamespacedKey ORDER = SpaceKeys.of("sell_order");
    private static final NamespacedKey TRAY = SpaceKeys.of("sell_tray");

    private static final NamespacedKey ID = SpaceKeys.of("id");
    private static final NamespacedKey DAY = SpaceKeys.of("day");
    private static final NamespacedKey PRICE = SpaceKeys.of("price");

    private final Player player;
    private final WaitingItems waiting;
    private final Messages messages;

    PlayerSeller(Player player, WaitingItems waiting, Messages messages) {
        this.messages = messages;
        this.player = player;
        this.waiting = waiting;
    }

    @Override
    public UUID id() {
        return this.player.getUniqueId();
    }

    @Override
    public String group() {
        return this.waiting.group();
    }

    private PersistentDataContainer data() {
        return this.player.getPersistentDataContainer();
    }

    // region Order
    @Override
    public @Nullable SaleOrder order() {
        PersistentDataContainer order = data().get(ORDER, PersistentDataType.TAG_CONTAINER);
        if (order == null) return null;
        String id = order.get(ID, PersistentDataType.STRING);
        String day = order.get(DAY, PersistentDataType.STRING);
        Long price = order.get(PRICE, PersistentDataType.LONG);
        GroupItems items = GroupItems.of(order);
        if (id == null || day == null || price == null || items == null) return null;
        return new SaleOrder(UUID.fromString(id), LocalDate.parse(day), price, items.group(), items.items());
    }

    @Override
    public void setOrder(@Nullable SaleOrder order) {
        if (order == null) {
            data().remove(ORDER);
            return;
        }
        PersistentDataContainer saved = new GroupItems(order.group(), order.items()).saved(data());
        saved.set(ID, PersistentDataType.STRING, order.id().toString());
        saved.set(DAY, PersistentDataType.STRING, order.day().toString());
        saved.set(PRICE, PersistentDataType.LONG, order.price());
        data().set(ORDER, PersistentDataType.TAG_CONTAINER, saved);
    }
    // endregion

    // region Tray
    /** What lies in the open window right now, and what the player holds with the mouse there. */
    void setTray(String group, List<ItemStack> items) {
        if (items.isEmpty()) data().remove(TRAY);
        else data().set(TRAY, PersistentDataType.TAG_CONTAINER, new GroupItems(group, items).saved(data()));
    }

    /** The server has crashed or stopped while the window was open: the items wait for the player now. */
    void keepTray() {
        PersistentDataContainer tray = data().get(TRAY, PersistentDataType.TAG_CONTAINER);
        GroupItems items = tray == null ? null : GroupItems.of(tray);
        if (items == null) return;
        keep(items.group(), items.items());
        data().remove(TRAY);
    }
    // endregion

    @Override
    public void keep(String group, List<ItemStack> items) {
        this.waiting.keep(group, items);
    }

    @Override
    public int handBack() {
        return this.waiting.handBack();
    }

    @Override
    public void save() {
        WaitingItems.save(this.player);
    }

    @Override
    public void tell(Component text) {
        this.player.sendMessage(this.messages.shownTo(this.player, text));
    }
}
