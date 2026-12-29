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
package de.datenente.cyberente.space.suit.effects;

import de.datenente.cyberente.space.suit.modules.SuitModule;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.entity.Player;

/**
 * Yellow hearts that take the damage and come back when nobody has hit the player for a while. {@link AttributeModules} makes
 * room for them, so without the module there are none.
 */
final class Shield {

    /** Half hearts for each level. */
    static final List<Double> POINTS = List.of(4.0, 8.0, 12.0);

    /** So long nobody may hit the player. */
    private static final List<Long> PAUSE_MILLIS = List.of(15_000L, 12_000L, 10_000L);

    /** Half hearts for each look, so one heart per second. */
    private static final double STEP = 1;

    /** When the shield last had to rest. */
    private final Map<UUID, Long> hits = new ConcurrentHashMap<>();

    /** Half hearts of this shield; in weak armor at least one. */
    static double points(Worn worn) {
        int level = worn.level(SuitModule.SHIELD);
        return level == 0 ? 0 : Math.max(1, worn.scaled(SuitModule.SHIELD, POINTS.get(level - 1)));
    }

    /** The player was hurt or has just put it on: changing clothes does not fill it. */
    void rest(Player player) {
        this.hits.put(player.getUniqueId(), System.currentTimeMillis());
    }

    void forget(Player player) {
        this.hits.remove(player.getUniqueId());
    }

    void tick(Player player, Worn worn) {
        int level = worn.level(SuitModule.SHIELD);
        if (level == 0) return;
        long hit = this.hits.computeIfAbsent(player.getUniqueId(), unknown -> System.currentTimeMillis());
        if (System.currentTimeMillis() - hit < PAUSE_MILLIS.get(level - 1)) return;
        double points = points(worn);
        // Golden apples can give more
        double present = player.getAbsorptionAmount();
        if (present < points) player.setAbsorptionAmount(Math.min(points, present + STEP));
    }
}
