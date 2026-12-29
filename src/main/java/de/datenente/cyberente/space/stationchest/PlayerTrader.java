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

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.waiting.GroupItems;
import de.datenente.cyberente.space.waiting.WaitingItems;
import java.util.List;
import java.util.UUID;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jspecify.annotations.Nullable;

/** A {@link Trader} on this server. The order is in the data of the player, next to the inventory. */
final class PlayerTrader implements Trader {

    private static final NamespacedKey ORDER = SpaceKeys.of("station_chest_order");

    private static final NamespacedKey ID = SpaceKeys.of("id");
    private static final NamespacedKey BASE = SpaceKeys.of("base");
    private static final NamespacedKey PAGE = SpaceKeys.of("page");
    private static final NamespacedKey KIND = SpaceKeys.of("kind");
    private static final NamespacedKey SLOT = SpaceKeys.of("slot");

    private final Player player;
    private final WaitingItems waiting;
    private final Messages messages;

    PlayerTrader(Player player, WaitingItems waiting, Messages messages) {
        this.player = player;
        this.waiting = waiting;
        this.messages = messages;
    }

    @Override
    public UUID id() {
        return this.player.getUniqueId();
    }

    @Override
    public String name() {
        return this.player.getName();
    }

    String group() {
        return this.waiting.group();
    }

    private PersistentDataContainer data() {
        return this.player.getPersistentDataContainer();
    }

    @Override
    public @Nullable ChestOrder order() {
        PersistentDataContainer saved = data().get(ORDER, PersistentDataType.TAG_CONTAINER);
        if (saved == null) return null;
        String id = saved.get(ID, PersistentDataType.STRING);
        String base = saved.get(BASE, PersistentDataType.STRING);
        Integer page = saved.get(PAGE, PersistentDataType.INTEGER);
        String kind = saved.get(KIND, PersistentDataType.STRING);
        Integer slot = saved.get(SLOT, PersistentDataType.INTEGER);
        GroupItems items = GroupItems.of(saved);
        if (id == null || base == null || page == null || kind == null || slot == null || items == null) {
            throw new IllegalStateException("Unknown order for a station chest at " + name());
        }
        return new ChestOrder(
                UUID.fromString(id),
                items.group(),
                new PageKey(base, page),
                ChestOrder.Kind.valueOf(kind),
                slot,
                items.items().getFirst());
    }

    @Override
    public void setOrder(@Nullable ChestOrder order) {
        if (order == null) {
            data().remove(ORDER);
            return;
        }
        PersistentDataContainer saved = new GroupItems(order.group(), List.of(order.item())).saved(data());
        saved.set(ID, PersistentDataType.STRING, order.id().toString());
        saved.set(BASE, PersistentDataType.STRING, order.page().base());
        saved.set(PAGE, PersistentDataType.INTEGER, order.page().number());
        saved.set(KIND, PersistentDataType.STRING, order.kind().name());
        saved.set(SLOT, PersistentDataType.INTEGER, order.slot());
        data().set(ORDER, PersistentDataType.TAG_CONTAINER, saved);
    }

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
    public void tell(String key, Object... values) {
        this.messages.send(this.player, key, values);
    }
}
