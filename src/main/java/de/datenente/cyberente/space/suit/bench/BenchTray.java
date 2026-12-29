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
package de.datenente.cyberente.space.suit.bench;

import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.waiting.GroupItems;
import de.datenente.cyberente.space.waiting.WaitingItems;
import de.datenente.cyberente.space.waiting.WaitingRoom;
import java.util.List;
import java.util.Optional;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jspecify.annotations.Nullable;

/**
 * The part that lies on the suit bench. It is only here, saved on the player next to the inventory it came from; the window
 * shows a picture of it. So there is no moment in which a crash would lose or double it. On the player's thread.
 */
final class BenchTray {

    private static final NamespacedKey KEY = SpaceKeys.of("suit_bench_tray");

    private final WaitingRoom waiting;

    BenchTray(WaitingRoom waiting) {
        this.waiting = waiting;
    }

    /** The worlds that share the inventory the player has now. */
    String group(Player player) {
        return this.waiting.of(player).group();
    }

    Optional<ItemStack> item(Player player) {
        return saved(player).map(saved -> saved.items().getFirst());
    }

    private static Optional<GroupItems> saved(Player player) {
        PersistentDataContainer saved = player.getPersistentDataContainer().get(KEY, PersistentDataType.TAG_CONTAINER);
        return Optional.ofNullable(saved)
                .map(GroupItems::of)
                .filter(items -> !items.items().isEmpty());
    }

    void set(Player player, @Nullable ItemStack item) {
        PersistentDataContainer data = player.getPersistentDataContainer();
        if (item == null || item.isEmpty()) {
            data.remove(KEY);
            return;
        }
        GroupItems items = new GroupItems(group(player), List.of(item));
        data.set(KEY, PersistentDataType.TAG_CONTAINER, items.saved(data));
    }

    /**
     * Empties the tray for good.
     *
     * @return what lay on it, for the caller to put somewhere
     */
    List<ItemStack> take(Player player) {
        List<ItemStack> items = item(player).stream().toList();
        set(player, null);
        return items;
    }

    /**
     * What lies on it waits for the player: he leaves, or has the inventory of other worlds by now. What has waited gets
     * into the inventory if it can.
     */
    void keep(Player player) {
        WaitingItems items = this.waiting.of(player);
        saved(player).ifPresent(saved -> {
            items.keep(saved.group(), saved.items());
            set(player, null);
        });
        items.handBack();
    }
}
