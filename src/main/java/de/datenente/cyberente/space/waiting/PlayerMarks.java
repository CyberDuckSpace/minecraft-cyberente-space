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

import io.papermc.paper.persistence.PersistentDataContainerView;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.bukkit.NamespacedKey;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jspecify.annotations.Nullable;

/**
 * Ids in the file of a player, next to the inventory: a save keeps a change of the items and of the ids together, so a
 * crash keeps both or neither. On the player's thread.
 */
public final class PlayerMarks {

    private final PersistentDataContainer data;
    private final NamespacedKey key;

    public PlayerMarks(PersistentDataContainer data, NamespacedKey key) {
        this.data = data;
        this.key = key;
    }

    public boolean has(String id) {
        return all().contains(id);
    }

    public void add(String id) {
        List<String> marks = new ArrayList<>(all());
        if (marks.contains(id)) return;
        marks.add(id);
        set(marks);
    }

    public void remove(String id) {
        List<String> marks = new ArrayList<>(all());
        if (marks.remove(id)) set(marks);
    }

    /** Forgets the others, for example those whose work was done right before a crash. */
    public void keepOnly(Set<String> kept) {
        List<String> marks = all();
        List<String> left = marks.stream().filter(kept::contains).toList();
        if (left.size() != marks.size()) set(left);
    }

    public List<String> all() {
        return read(this.data.get(this.key, PersistentDataType.LIST.strings()));
    }

    /** What a saved file says, for example that of a player who is not here. */
    public static List<String> read(PersistentDataContainerView data, NamespacedKey key) {
        return read(data.get(key, PersistentDataType.LIST.strings()));
    }

    private static List<String> read(@Nullable List<String> marks) {
        return marks == null ? List.of() : marks;
    }

    private void set(List<String> marks) {
        if (marks.isEmpty()) this.data.remove(this.key);
        else this.data.set(this.key, PersistentDataType.LIST.strings(), marks);
    }
}
