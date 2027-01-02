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
import java.util.UUID;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jspecify.annotations.Nullable;

/**
 * Something on its way from a player into the auction house. It is saved on the player, so in the same file as the
 * inventory: either the inventory has the items or this. It is taken off only when the database has it, and handed in again
 * after a crash or without a database. A player has at most one.
 */
sealed interface Handover permits Consignment, OfferChange {

    NamespacedKey ID = SpaceKeys.of("id");

    /** The database takes each one only once. */
    UUID id();

    /** The station where the items go if the database does not want them. */
    String base();

    /** Where it is on the player. */
    NamespacedKey key();

    /** Everything except the {@link #id}. */
    void write(PersistentDataContainer saved);

    // region Saved on the player
    /** On the player's thread. */
    static @Nullable Handover of(Player player) {
        Consignment consignment = Consignment.of(player);
        return consignment == null ? OfferChange.of(player) : consignment;
    }

    static @Nullable PersistentDataContainer saved(Player player, NamespacedKey key) {
        return player.getPersistentDataContainer().get(key, PersistentDataType.TAG_CONTAINER);
    }

    default void save(Player player) {
        PersistentDataContainer data = player.getPersistentDataContainer();
        PersistentDataContainer saved = data.getAdapterContext().newPersistentDataContainer();
        saved.set(ID, PersistentDataType.STRING, id().toString());
        write(saved);
        data.set(key(), PersistentDataType.TAG_CONTAINER, saved);
    }

    /** Only this one. */
    default void clear(Player player) {
        PersistentDataContainer saved = saved(player, key());
        if (saved != null && id().toString().equals(saved.get(ID, PersistentDataType.STRING))) {
            player.getPersistentDataContainer().remove(key());
        }
    }
    // endregion
}
