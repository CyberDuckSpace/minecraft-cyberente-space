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
import io.papermc.paper.datacomponent.item.ItemLore;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.inventory.ItemStack;

/**
 * Shows the {@link Charge} on the item: two lines at the end of its description, and the bar below it. The lines carry a mark
 * nobody sees, so they are found again whatever else has changed the description. Changes the item itself.
 */
public final class ChargeLook {

    private static final String MARK = "cyberente:battery/";
    private static final int LINES = 2;

    private final ChargeText text;

    public ChargeLook(ChargeText text) {
        this.text = text;
    }

    /** Does nothing if the item shows it already. */
    public void show(ItemStack item, DeviceKind kind, Charge charge) {
        String mark = MARK + charge.used() + "/" + charge.worn();
        List<Component> present = lore(item);
        if (!shows(present, mark)) {
            List<Component> lines = without(present);
            for (Component line : this.text.lore(charge)) {
                lines.add(line.decoration(TextDecoration.ITALIC, false).insertion(mark));
            }
            item.setData(DataComponentTypes.LORE, ItemLore.lore(lines));
        }
        if (kind.hasDurability()) return;
        // At the end of its bar the game would call it broken
        int damage = Math.min(charge.used(), Charge.FULL - 1);
        boolean hasBar = item.hasData(DataComponentTypes.MAX_DAMAGE);
        if (hasBar && Objects.equals(item.getData(DataComponentTypes.DAMAGE), damage)) return;
        item.setData(DataComponentTypes.MAX_DAMAGE, Charge.FULL);
        item.setData(DataComponentTypes.DAMAGE, damage);
    }

    /** As if there were no batteries. */
    public static void hide(ItemStack item, DeviceKind kind) {
        List<Component> present = lore(item);
        List<Component> lines = without(present);
        if (lines.size() != present.size()) item.setData(DataComponentTypes.LORE, ItemLore.lore(lines));
        if (kind.hasDurability() || !item.hasData(DataComponentTypes.MAX_DAMAGE)) return;
        // Not reset: a gun can be a crossbow inside, which has both by itself
        item.unsetData(DataComponentTypes.DAMAGE);
        item.unsetData(DataComponentTypes.MAX_DAMAGE);
    }

    private static List<Component> lore(ItemStack item) {
        ItemLore lore = item.getData(DataComponentTypes.LORE);
        return lore == null ? List.of() : lore.lines();
    }

    static List<Component> without(List<Component> lines) {
        List<Component> others = new ArrayList<>(lines);
        others.removeIf(line -> line.insertion() != null && line.insertion().startsWith(MARK));
        return others;
    }

    /** Whether these are its last lines. */
    static boolean shows(List<Component> lines, String mark) {
        int from = lines.size() - LINES;
        return from >= 0 && lines.subList(from, lines.size()).stream().allMatch(line -> mark.equals(line.insertion()));
    }
}
