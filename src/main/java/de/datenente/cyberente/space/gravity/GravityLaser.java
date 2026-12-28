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
package de.datenente.cyberente.space.gravity;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.missions.gear.Gear;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.components.CustomModelDataComponent;
import org.bukkit.persistence.PersistentDataType;
import org.jspecify.annotations.Nullable;

/** The gravity laser as item, see {@link HeavyObject}. The own one stays, the one of a mission is {@link Gear}. */
public final class GravityLaser {

    /** Of the extra item and of the look in the resource pack. */
    public static final String ID = "gravity_laser";

    /** Does nothing on its own. Without the resource pack it still looks like a tool. */
    static final Material MATERIAL = Material.BREEZE_ROD;

    private static final NamespacedKey KEY = SpaceKeys.of(ID);

    private final Messages messages;

    public GravityLaser(Messages messages) {
        this.messages = messages;
    }

    /** One to keep. */
    public ItemStack create() {
        ItemStack item = ItemStack.of(MATERIAL);
        item.editMeta(meta -> {
            meta.displayName(name().decoration(TextDecoration.ITALIC, false));
            meta.lore(lore().stream()
                    .map(line -> line.decoration(TextDecoration.ITALIC, false))
                    .toList());
            mark(meta);
        });
        return item;
    }

    /**
     * One that is only lent.
     *
     * @param run of a mission, see {@link Gear}
     */
    public ItemStack lend(String run) {
        ItemStack item = Gear.create(MATERIAL, run, name(), lore(), null);
        item.editMeta(GravityLaser::mark);
        return item;
    }

    private Component name() {
        return this.messages.text("gravity.item.name");
    }

    private List<Component> lore() {
        return this.messages.lines("gravity.item.lore");
    }

    private static void mark(ItemMeta meta) {
        meta.setMaxStackSize(1);
        // The pack replaces the look of items with this name; without it the item keeps its own
        CustomModelDataComponent look = meta.getCustomModelDataComponent();
        look.setStrings(List.of(KEY.asString()));
        meta.setCustomModelDataComponent(look);
        meta.getPersistentDataContainer().set(KEY, PersistentDataType.BOOLEAN, true);
    }

    static boolean isLaser(@Nullable ItemStack item) {
        return item != null
                && item.getType() == MATERIAL
                && item.getPersistentDataContainer().has(KEY);
    }
}
