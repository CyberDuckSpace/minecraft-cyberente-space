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
package de.datenente.cyberente.space.vehicles.owners;

import de.datenente.cyberente.space.SpaceKeys;
import io.papermc.paper.persistence.PersistentDataContainerView;
import java.util.OptionalLong;
import java.util.UUID;
import org.bukkit.NamespacedKey;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jspecify.annotations.Nullable;

/** Whose vehicle it is and when they last used it, as its root saves it. Each kind of vehicle has its own key for the owner. */
public final class OwnerTag {

    /** When the owner last sat in it (ms of the clock). */
    private static final NamespacedKey USED = SpaceKeys.of("vehicle_used");

    private OwnerTag() {}

    public static @Nullable UUID read(PersistentDataContainerView container, NamespacedKey key) {
        String id = container.get(key, PersistentDataType.STRING);
        try {
            return id == null ? null : UUID.fromString(id);
        } catch (IllegalArgumentException notAnId) {
            return null;
        }
    }

    public static void write(PersistentDataContainer container, NamespacedKey key, UUID owner) {
        container.set(key, PersistentDataType.STRING, owner.toString());
    }

    /** Empty for vehicles from before it was saved. */
    static OptionalLong usedAt(PersistentDataContainerView container) {
        Long time = container.get(USED, PersistentDataType.LONG);
        return time == null ? OptionalLong.empty() : OptionalLong.of(time);
    }

    static void writeUsedAt(PersistentDataContainer container, long time) {
        container.set(USED, PersistentDataType.LONG, time);
    }
}
