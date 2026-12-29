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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Random;
import java.util.UUID;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

class LootTest {

    private long now;

    @Test
    void theChanceDecidesAndTheAmountStaysInRange() {
        Loot always = new Loot(Material.STRING, 1, 3, 100);
        Loot never = new Loot(Material.DIAMOND, 1, 1, 0);
        Random random = new Random(1);
        for (int round = 0; round < 100; round++) {
            List<Loot.Drop> drops = Loot.roll(List.of(always, never), random);
            assertEquals(1, drops.size());
            assertEquals(Material.STRING, drops.getFirst().item());
            assertTrue(drops.getFirst().amount() >= 1 && drops.getFirst().amount() <= 3);
        }
    }

    @Test
    void anHourOnlyHasSoMuchLoot() {
        LootLimit limit = new LootLimit(2, () -> this.now);
        UUID player = new UUID(0, 1);
        assertTrue(limit.take(player));
        this.now = LootLimit.HOUR_MILLIS / 2;
        assertTrue(limit.take(player));
        assertFalse(limit.take(player), "the third one");
        assertTrue(limit.take(new UUID(0, 2)), "everybody has their own");
        this.now = LootLimit.HOUR_MILLIS;
        assertTrue(limit.take(player), "the first one is an hour ago");
        assertFalse(limit.take(player), "the second one is not");
    }

    @Test
    void withoutLootThereIsNone() {
        assertFalse(new LootLimit(0, () -> 0).take(new UUID(0, 1)));
    }
}
