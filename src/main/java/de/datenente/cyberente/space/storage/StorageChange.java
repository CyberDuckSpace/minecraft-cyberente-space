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
package de.datenente.cyberente.space.storage;

import de.datenente.cyberente.space.SpaceKeys;
import io.papermc.paper.persistence.PersistentDataContainerView;
import io.papermc.paper.persistence.PersistentDataViewHolder;
import java.util.UUID;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jspecify.annotations.Nullable;

/**
 * What a compartment has after the player has moved something. It is saved on the player, so in the same file as the
 * inventory: after a crash both are from the same moment. The database gets it only when that file is written, and once
 * more after a crash; the version tells whether it has it already.
 *
 * @param version higher than that of the contents before
 * @param stacks how many slots are used
 * @param cursor what the player holds with the mouse, which the game does not save; {@code null} for nothing
 */
record StorageChange(Compartment compartment, long version, byte[] contents, int stacks, byte @Nullable [] cursor) {

    private static final NamespacedKey CHANGE = SpaceKeys.of("storage_change");
    /** Whose compartment it is; missing if it is that of the player. */
    private static final NamespacedKey OWNER = SpaceKeys.of("owner");

    private static final NamespacedKey BASE = SpaceKeys.of("base");
    private static final NamespacedKey NUMBER = SpaceKeys.of("number");
    private static final NamespacedKey VERSION = SpaceKeys.of("version");
    private static final NamespacedKey CONTENTS = SpaceKeys.of("contents");
    private static final NamespacedKey STACKS = SpaceKeys.of("stacks");
    private static final NamespacedKey CURSOR = SpaceKeys.of("cursor");

    /** Makes sure that what was held comes back only once. */
    String cursorKey() {
        return "cursor:" + this.compartment.player() + ":" + this.compartment.base() + ":" + this.compartment.number()
                + ":" + this.version;
    }

    boolean isSame(@Nullable StorageChange other) {
        return other != null && this.version == other.version && this.compartment.equals(other.compartment);
    }

    // region Saved on the player
    /** For players who are not there this reads their file. */
    static @Nullable StorageChange of(UUID uuid, PersistentDataViewHolder player) {
        PersistentDataContainerView change =
                player.getPersistentDataContainer().get(CHANGE, PersistentDataType.TAG_CONTAINER);
        if (change == null) return null;
        String base = change.get(BASE, PersistentDataType.STRING);
        Integer number = change.get(NUMBER, PersistentDataType.INTEGER);
        Long version = change.get(VERSION, PersistentDataType.LONG);
        byte[] contents = change.get(CONTENTS, PersistentDataType.BYTE_ARRAY);
        Integer stacks = change.get(STACKS, PersistentDataType.INTEGER);
        if (base == null || number == null || version == null || contents == null || stacks == null) return null;
        String owner = change.get(OWNER, PersistentDataType.STRING);
        return new StorageChange(
                new Compartment(owner == null ? uuid : UUID.fromString(owner), base, number),
                version,
                contents,
                stacks,
                change.get(CURSOR, PersistentDataType.BYTE_ARRAY));
    }

    static @Nullable StorageChange of(Player player) {
        return of(player.getUniqueId(), player);
    }

    /** Replaces the one from before. */
    void save(Player player) {
        PersistentDataContainer data = player.getPersistentDataContainer();
        PersistentDataContainer change = data.getAdapterContext().newPersistentDataContainer();
        if (!this.compartment.player().equals(player.getUniqueId())) {
            change.set(
                    OWNER, PersistentDataType.STRING, this.compartment.player().toString());
        }
        change.set(BASE, PersistentDataType.STRING, this.compartment.base());
        change.set(NUMBER, PersistentDataType.INTEGER, this.compartment.number());
        change.set(VERSION, PersistentDataType.LONG, this.version);
        change.set(CONTENTS, PersistentDataType.BYTE_ARRAY, this.contents);
        change.set(STACKS, PersistentDataType.INTEGER, this.stacks);
        if (this.cursor != null) change.set(CURSOR, PersistentDataType.BYTE_ARRAY, this.cursor);
        data.set(CHANGE, PersistentDataType.TAG_CONTAINER, change);
    }

    /** The database has it, so the player does not have to keep it; a newer one stays. */
    void clear(Player player) {
        if (isSame(of(player))) player.getPersistentDataContainer().remove(CHANGE);
    }
    // endregion
}
