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
package de.datenente.cyberente.space.life;

import de.datenente.cyberente.space.SpaceKeys;
import java.util.Optional;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mob;
import org.bukkit.persistence.PersistentDataType;

/**
 * The mark of the hostile mobs that roam Mars and rarely the moon, in their PersistentDataContainer. They have a name like the enemies of missions, but
 * belong to nobody: guards may shoot them.
 */
public final class PlanetMonsters {

    /** Its value is {@link MonsterKind#id}. */
    private static final NamespacedKey KEY = SpaceKeys.of("planet_monster");

    private PlanetMonsters() {}

    static void mark(Mob mob, MonsterKind kind) {
        mob.getPersistentDataContainer().set(KEY, PersistentDataType.STRING, kind.id());
    }

    /** On the region of the entity. */
    public static boolean isOne(Entity entity) {
        return kindOf(entity).isPresent();
    }

    static Optional<MonsterKind> kindOf(Entity entity) {
        return Optional.ofNullable(entity.getPersistentDataContainer().get(KEY, PersistentDataType.STRING))
                .flatMap(MonsterKind::of);
    }
}
