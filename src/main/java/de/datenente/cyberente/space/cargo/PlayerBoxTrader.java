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
package de.datenente.cyberente.space.cargo;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.freight.BoxPlace;
import de.datenente.cyberente.space.freight.BoxSize;
import de.datenente.cyberente.space.waiting.WaitingItems;
import java.util.List;
import java.util.UUID;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jspecify.annotations.Nullable;

/** A {@link BoxTrader} on this server. The trade is in the data of the player, next to the inventory. */
final class PlayerBoxTrader implements BoxTrader {

    private static final NamespacedKey TRADE = SpaceKeys.of("cargo_trade");
    private static final NamespacedKey ID = SpaceKeys.of("id");
    private static final NamespacedKey GROUP = SpaceKeys.of("group");
    private static final NamespacedKey BOX = SpaceKeys.of("box");
    private static final NamespacedKey SIZE = SpaceKeys.of("size");
    private static final NamespacedKey PLACE = SpaceKeys.of("place");

    private final Player player;
    private final WaitingItems waiting;
    private final BoxItem item;
    private final Messages messages;

    PlayerBoxTrader(Player player, WaitingItems waiting, BoxItem item, Messages messages) {
        this.player = player;
        this.waiting = waiting;
        this.item = item;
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
    public @Nullable BoxTrade trade() {
        PersistentDataContainer saved = data().get(TRADE, PersistentDataType.TAG_CONTAINER);
        if (saved == null) return null;
        String id = saved.get(ID, PersistentDataType.STRING);
        String group = saved.get(GROUP, PersistentDataType.STRING);
        String box = saved.get(BOX, PersistentDataType.STRING);
        String size = saved.get(SIZE, PersistentDataType.STRING);
        String place = saved.get(PLACE, PersistentDataType.STRING);
        if (id == null || group == null || box == null || size == null) {
            throw new IllegalStateException("Unknown trade with a cargo box at " + name());
        }
        return new BoxTrade(
                UUID.fromString(id),
                group,
                UUID.fromString(box),
                BoxSize.valueOf(size),
                place == null ? null : BoxPlace.parse(place));
    }

    @Override
    public void setTrade(@Nullable BoxTrade trade) {
        if (trade == null) {
            data().remove(TRADE);
            return;
        }
        PersistentDataContainer saved = data().getAdapterContext().newPersistentDataContainer();
        saved.set(ID, PersistentDataType.STRING, trade.id().toString());
        saved.set(GROUP, PersistentDataType.STRING, trade.group());
        saved.set(BOX, PersistentDataType.STRING, trade.box().toString());
        saved.set(SIZE, PersistentDataType.STRING, trade.size().name());
        if (trade.place() != null)
            saved.set(PLACE, PersistentDataType.STRING, trade.place().save());
        data().set(TRADE, PersistentDataType.TAG_CONTAINER, saved);
    }

    @Override
    public void give(String group, BoxSize size) {
        this.waiting.keep(group, List.of(this.item.create(size)));
        if (this.waiting.handBack() > 0) tell("cargo.waiting");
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
