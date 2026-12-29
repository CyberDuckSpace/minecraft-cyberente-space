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

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.random.RandomGenerator;
import org.bukkit.Material;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.inventory.ItemStack;

/**
 * Something a creature can leave behind.
 *
 * @param chance in percent
 */
public record Loot(Material item, int min, int max, int chance) {

    static final int CERTAIN = 100;

    /** What falls to the ground. */
    record Drop(Material item, int amount) {}

    /** Adds it to what somebody dead leaves. A block without an item, such as fire, is nothing. */
    static void drop(List<Loot> table, EntityDeathEvent event) {
        for (Drop drop : roll(table, ThreadLocalRandom.current())) {
            if (drop.item().isItem()) event.getDrops().add(ItemStack.of(drop.item(), drop.amount()));
        }
    }

    /** Each entry on its own. */
    static List<Drop> roll(List<Loot> table, RandomGenerator random) {
        List<Drop> drops = new ArrayList<>();
        for (Loot loot : table) {
            if (random.nextInt(CERTAIN) >= loot.chance()) continue;
            drops.add(new Drop(loot.item(), random.nextInt(loot.min(), loot.max() + 1)));
        }
        return drops;
    }
}
