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

import java.util.UUID;
import org.hibernate.Session;

/**
 * Items for the storage of a player, as part of the transaction in which they leave another place: they are always in
 * exactly one of the two. See {@link StorageService} for everybody who has no transaction.
 */
public final class Deliveries {

    /** Key of the storages of this server or group (ADR-074). */
    private final String scope;

    /** @param scope from {@code DataScopes}, for {@code space} */
    public Deliveries(String scope) {
        this.scope = scope;
    }

    /**
     * Nothing happens if the key was used, also by a transaction of another server that is just running.
     *
     * @param base see {@link StationBase#id}
     * @param items as {@link StoredItems#write} makes them
     * @param key see {@link StorageService#put}
     */
    public void add(Session session, UUID player, String base, byte[] items, String key) {
        session.createNativeMutationQuery("INSERT INTO " + SQLDelivery.TABLE
                        + " (scope, deliveryKey, playerUuid, base, items) VALUES (:scope, :key, :player, :base, :items)"
                        + " ON DUPLICATE KEY UPDATE deliveryKey = deliveryKey")
                .setParameter("scope", this.scope)
                .setParameter("key", key)
                .setParameter("player", player.toString())
                .setParameter("base", base)
                .setParameter("items", items)
                .executeUpdate();
    }
}
