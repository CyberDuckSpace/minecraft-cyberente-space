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
package de.datenente.cyberente.space.waiting;

import de.datenente.cyberente.space.SpaceKeys;
import io.papermc.paper.persistence.PersistentDataContainerView;
import java.util.List;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jspecify.annotations.Nullable;

/**
 * Items with the worlds they are from.
 *
 * @param group of worlds that share an inventory, see {@link WaitingItems#group}
 */
public record GroupItems(String group, List<ItemStack> items) {

    /** All worlds share one inventory. */
    static final String NO_GROUP = "";

    private static final NamespacedKey GROUP = SpaceKeys.of("group");
    private static final NamespacedKey ITEMS = SpaceKeys.of("items");

    public static @Nullable GroupItems of(PersistentDataContainerView saved) {
        String group = saved.get(GROUP, PersistentDataType.STRING);
        byte[] items = saved.get(ITEMS, PersistentDataType.BYTE_ARRAY);
        if (group == null || items == null) return null;
        return new GroupItems(group, List.of(ItemStack.deserializeItemsFromBytes(items)));
    }

    /** @param player the data it will be put into */
    public PersistentDataContainer saved(PersistentDataContainer player) {
        PersistentDataContainer saved = player.getAdapterContext().newPersistentDataContainer();
        saved.set(GROUP, PersistentDataType.STRING, this.group);
        saved.set(ITEMS, PersistentDataType.BYTE_ARRAY, ItemStack.serializeItemsAsBytes(this.items));
        return saved;
    }

    boolean fits(String inventory) {
        return this.group.equals(inventory) || this.group.equals(NO_GROUP) || inventory.equals(NO_GROUP);
    }
}
