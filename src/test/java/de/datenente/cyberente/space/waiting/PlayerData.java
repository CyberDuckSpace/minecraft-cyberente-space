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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.HashMap;
import java.util.Map;
import org.bukkit.NamespacedKey;
import org.bukkit.persistence.PersistentDataAdapterContext;
import org.bukkit.persistence.PersistentDataContainer;

/** The data of a player that is saved with the inventory, for tests. */
public final class PlayerData {

    private PlayerData() {}

    /** Reads and writes {@code data}. */
    public static PersistentDataContainer container(Map<NamespacedKey, Object> data) {
        PersistentDataContainer container = mock();
        PersistentDataAdapterContext context = mock();
        when(container.getAdapterContext()).thenReturn(context);
        when(context.newPersistentDataContainer()).thenAnswer(call -> container(new HashMap<>()));
        when(container.has(any())).thenAnswer(call -> data.containsKey(call.<NamespacedKey>getArgument(0)));
        when(container.get(any(), any())).thenAnswer(call -> data.get(call.<NamespacedKey>getArgument(0)));
        when(container.getOrDefault(any(), any(), any()))
                .thenAnswer(call -> data.getOrDefault(call.<NamespacedKey>getArgument(0), call.getArgument(2)));
        doAnswer(call -> data.put(call.getArgument(0), call.getArgument(2)))
                .when(container)
                .set(any(), any(), any());
        doAnswer(call -> data.remove(call.<NamespacedKey>getArgument(0)))
                .when(container)
                .remove(any());
        return container;
    }
}
