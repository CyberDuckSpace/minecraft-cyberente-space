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
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.bukkit.NamespacedKey;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

/**
 * The {@link RewardGrant}s a player has received, in his file next to the inventory: a crash keeps both or neither. An id
 * stays until the database has forgotten the grant. On the player's thread.
 */
final class GrantMarks {

    private static final NamespacedKey KEY = SpaceKeys.of("mission_grants");

    private final PersistentDataContainer data;

    GrantMarks(PersistentDataContainer data) {
        this.data = data;
    }

    boolean has(String grant) {
        return all().contains(grant);
    }

    void add(String grant) {
        List<String> marks = new ArrayList<>(all());
        if (marks.contains(grant)) return;
        marks.add(grant);
        set(marks);
    }

    void remove(String grant) {
        List<String> marks = new ArrayList<>(all());
        if (marks.remove(grant)) set(marks);
    }

    /** Forgets those the database does not know any more, for example after a crash right after it forgot them. */
    void keepOnly(Set<String> open) {
        List<String> marks = all();
        List<String> kept = marks.stream().filter(open::contains).toList();
        if (kept.size() != marks.size()) set(kept);
    }

    List<String> all() {
        List<String> marks = this.data.get(KEY, PersistentDataType.LIST.strings());
        return marks == null ? List.of() : marks;
    }

    private void set(List<String> marks) {
        if (marks.isEmpty()) this.data.remove(KEY);
        else this.data.set(KEY, PersistentDataType.LIST.strings(), marks);
    }
}
