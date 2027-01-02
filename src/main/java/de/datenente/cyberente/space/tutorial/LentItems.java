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
package de.datenente.cyberente.space.tutorial;

import de.datenente.cyberente.space.missions.gear.Gear;
import de.datenente.cyberente.space.missions.gear.GearSweep;
import java.util.OptionalInt;
import java.util.stream.IntStream;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

/** What the tutorial lends: it cannot be given away and vanishes at the end, see {@link #takeBack}. */
final class LentItems {

    static final String RUN = Gear.outsideRun("tutorial");

    private static final int HOTBAR = 9;

    private LentItems() {}

    static ItemStack lend(ItemStack item) {
        return Gear.lend(item, RUN);
    }

    static boolean isLent(ItemStack item) {
        return Gear.run(item).filter(RUN::equals).isPresent();
    }

    static boolean isHeldBy(Player player) {
        return isLent(player.getInventory().getItemInMainHand());
    }

    /** @return false if he has no room in the hotbar: nobody has to clear up first */
    static boolean giveInHand(Player player, ItemStack item) {
        PlayerInventory items = player.getInventory();
        int held = items.getHeldItemSlot();
        OptionalInt free = IntStream.concat(IntStream.of(held), IntStream.range(0, HOTBAR))
                .filter(slot -> {
                    ItemStack there = items.getItem(slot);
                    return there == null || there.isEmpty();
                })
                .findFirst();
        if (free.isEmpty()) return false;
        items.setItem(free.getAsInt(), lend(item));
        items.setHeldItemSlot(free.getAsInt());
        return true;
    }

    /** Whatever he has of it. On his thread. */
    static void takeBack(Player player) {
        GearSweep.sweep(player, RUN::equals);
        GearSweep.sweep(player.getOpenInventory().getTopInventory(), RUN::equals);
    }
}
