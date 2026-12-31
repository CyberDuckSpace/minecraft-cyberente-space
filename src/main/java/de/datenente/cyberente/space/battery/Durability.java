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
package de.datenente.cyberente.space.battery;

import io.papermc.paper.datacomponent.DataComponentTypes;
import java.util.Objects;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/** The durability of the game, for things that stop at their last point instead of breaking. */
public final class Durability {

    private static final int PERCENT = 100;

    private Durability() {}

    /** How often it can be damaged before only the last point is left. */
    public static int spare(ItemStack item) {
        Integer max = max(item);
        return max == null ? Integer.MAX_VALUE : max - 1 - damage(item);
    }

    /** 0 is as new, 100 has only the last point left. */
    public static int worn(ItemStack item) {
        Integer max = max(item);
        return max == null ? 0 : percent(damage(item), max - 1);
    }

    /** Whatever is worn a bit shows it. */
    static int percent(int damage, int spare) {
        if (spare <= 0) return PERCENT;
        return Math.clamp(Math.ceilDiv(damage * PERCENT, spare), 0, damage >= spare ? PERCENT : PERCENT - 1);
    }

    /** @param percent of its whole durability it gets back */
    public static void repair(ItemStack item, int percent) {
        Integer max = max(item);
        if (max == null) return;
        int back = Math.ceilDiv(max * percent, PERCENT);
        item.setData(DataComponentTypes.DAMAGE, Math.max(0, damage(item) - back));
    }

    private static int damage(ItemStack item) {
        return Objects.requireNonNullElse(item.getData(DataComponentTypes.DAMAGE), 0);
    }

    /** Null if it lasts forever. */
    private static @Nullable Integer max(ItemStack item) {
        return item.hasData(DataComponentTypes.UNBREAKABLE) ? null : item.getData(DataComponentTypes.MAX_DAMAGE);
    }
}
