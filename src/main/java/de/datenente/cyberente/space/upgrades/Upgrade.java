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
package de.datenente.cyberente.space.upgrades;

import java.util.List;
import org.bukkit.Material;
import org.jspecify.annotations.Nullable;

/**
 * Something about an item that gets better level by level, see {@link Upgradable}.
 *
 * @param id saved in items, so it never changes; different from all others of the plugin
 * @param nameKey of the message with its name
 * @param icon on buttons
 * @param prices of each level, the first one for level 1; without any it cannot get better
 * @param device what it is a value of; null if its name says enough
 */
public record Upgrade(
        String id,
        String nameKey,
        Material icon,
        List<Price> prices,
        @Nullable Device device) {

    public Upgrade {
        prices = List.copyOf(prices);
    }

    public Upgrade(String id, String nameKey, Material icon, List<Price> prices) {
        this(id, nameKey, icon, prices, null);
    }

    public int maxLevel() {
        return this.prices.size();
    }

    /** @param level from 1 */
    public Price price(int level) {
        return this.prices.get(level - 1);
    }
}
