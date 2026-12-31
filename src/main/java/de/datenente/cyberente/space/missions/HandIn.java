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
package de.datenente.cyberente.space.missions;

import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.waiting.GroupItems;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.bukkit.NamespacedKey;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

/**
 * Items a player hands in for a mission, from the moment they leave the inventory until the database has answered. They are
 * in the file of the player that long, see {@link HandIns}.
 *
 * @param id the database writes it down together with the progress
 */
record HandIn(String id, GroupItems items) {

    private static final NamespacedKey HELD = SpaceKeys.of("mission_hand_ins");
    private static final NamespacedKey ID = SpaceKeys.of("id");

    /** Those without an answer yet. */
    static List<HandIn> all(PersistentDataContainer player) {
        List<PersistentDataContainer> held = player.get(HELD, PersistentDataType.LIST.dataContainers());
        if (held == null) return List.of();
        List<HandIn> all = new ArrayList<>();
        for (PersistentDataContainer saved : held) {
            String id = saved.get(ID, PersistentDataType.STRING);
            GroupItems items = GroupItems.of(saved);
            if (id == null || items == null) throw new IllegalStateException("Unknown items are handed in");
            all.add(new HandIn(id, items));
        }
        return List.copyOf(all);
    }

    void add(PersistentDataContainer player) {
        List<HandIn> all = new ArrayList<>(all(player));
        all.add(this);
        set(player, all);
    }

    /** The one with this id, which is not there any more afterwards; empty if it was gone already. */
    static Optional<HandIn> remove(PersistentDataContainer player, String id) {
        List<HandIn> all = new ArrayList<>(all(player));
        Optional<HandIn> found =
                all.stream().filter(handIn -> handIn.id.equals(id)).findFirst();
        found.ifPresent(handIn -> {
            all.remove(handIn);
            set(player, all);
        });
        return found;
    }

    private static void set(PersistentDataContainer player, List<HandIn> all) {
        if (all.isEmpty()) {
            player.remove(HELD);
            return;
        }
        List<PersistentDataContainer> held = all.stream()
                .map(handIn -> {
                    PersistentDataContainer saved = handIn.items.saved(player);
                    saved.set(ID, PersistentDataType.STRING, handIn.id);
                    return saved;
                })
                .toList();
        player.set(HELD, PersistentDataType.LIST.dataContainers(), held);
    }
}
