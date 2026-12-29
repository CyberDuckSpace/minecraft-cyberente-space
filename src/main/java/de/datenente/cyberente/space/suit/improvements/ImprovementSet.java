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
package de.datenente.cyberente.space.suit.improvements;

import de.datenente.cyberente.space.SpaceKeys;
import io.papermc.paper.persistence.PersistentDataContainerView;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import org.bukkit.NamespacedKey;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

/** The levels of a part of a suit, as saved in the item. Does not change; each step makes a new one. */
public record ImprovementSet(Map<Improvement, Integer> levels) {

    private static final NamespacedKey KEY = SpaceKeys.of("suit_improvements");

    public static final ImprovementSet NONE = new ImprovementSet(Map.of());

    public ImprovementSet {
        levels = levels.isEmpty() ? Map.of() : Collections.unmodifiableMap(new EnumMap<>(levels));
    }

    /** 0 if it is as it was made. */
    public int level(Improvement improvement) {
        return this.levels.getOrDefault(improvement, 0);
    }

    public ImprovementSet with(Improvement improvement, int level) {
        Map<Improvement, Integer> changed = new EnumMap<>(Improvement.class);
        changed.putAll(this.levels);
        if (level > 0) changed.put(improvement, level);
        else changed.remove(improvement);
        return new ImprovementSet(changed);
    }

    public boolean isEmpty() {
        return this.levels.isEmpty();
    }

    // region In the item
    public static ImprovementSet read(PersistentDataContainerView item) {
        PersistentDataContainer saved = item.get(KEY, PersistentDataType.TAG_CONTAINER);
        if (saved == null) return NONE;
        Map<Improvement, Integer> levels = new EnumMap<>(Improvement.class);
        for (Improvement improvement : Improvement.values()) {
            Integer level = saved.get(SpaceKeys.of(improvement.id()), PersistentDataType.INTEGER);
            if (level != null && level > 0) levels.put(improvement, Math.min(level, Improvement.MAX_LEVEL));
        }
        return new ImprovementSet(levels);
    }

    /** What this version does not know stays in the item. */
    public void write(PersistentDataContainer item) {
        PersistentDataContainer saved = item.get(KEY, PersistentDataType.TAG_CONTAINER);
        if (saved == null) saved = item.getAdapterContext().newPersistentDataContainer();
        for (Improvement improvement : Improvement.values()) {
            NamespacedKey key = SpaceKeys.of(improvement.id());
            int level = level(improvement);
            if (level == 0) saved.remove(key);
            else saved.set(key, PersistentDataType.INTEGER, level);
        }
        if (saved.isEmpty()) item.remove(KEY);
        else item.set(KEY, PersistentDataType.TAG_CONTAINER, saved);
    }
    // endregion
}
