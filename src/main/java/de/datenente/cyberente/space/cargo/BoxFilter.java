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
package de.datenente.cyberente.space.cargo;

import de.datenente.cyberente.space.suit.backpack.BackpackContents;
import de.datenente.cyberente.space.vehicles.ship.cargo.CargoShips;
import io.papermc.paper.datacomponent.DataComponentTypes;
import java.util.function.Predicate;
import org.bukkit.inventory.ItemStack;

/** What may be put into a cargo box: nothing that has a content of its own, or boxes in boxes would grow without end. */
final class BoxFilter {

    private BoxFilter() {}

    /** @param isCrate whether it is an old loading crate, which becomes a box as well */
    static boolean accepts(ItemStack item, Predicate<ItemStack> isCrate) {
        // Also an empty bundle: it can be filled inside
        return BoxItem.size(item).isEmpty()
                && !isCrate.test(item)
                && !item.hasData(DataComponentTypes.BUNDLE_CONTENTS)
                && !CargoShips.isLoaded(item)
                && BackpackContents.isAllowed(item);
    }
}
