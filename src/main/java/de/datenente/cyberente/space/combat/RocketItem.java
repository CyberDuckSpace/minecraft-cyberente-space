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
package de.datenente.cyberente.space.combat;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.utils.CustomShapedRecipe;
import java.util.List;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.components.CustomModelDataComponent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.jspecify.annotations.Nullable;

/** The ammunition of the {@link Rockets}: paper, so a click does nothing, that looks like a firework rocket. */
public final class RocketItem {
    /** Of the extra item, the recipe and the look in the resource pack. */
    public static final String ID = "ship_rocket";

    private static final Material MATERIAL = Material.PAPER;
    /** Without the resource pack. */
    static final Material LOOK = Material.FIREWORK_ROCKET;

    private static final int FROM_ONE_RECIPE = 4;
    private static final NamespacedKey KEY = SpaceKeys.of(ID);

    private final Messages messages;

    public RocketItem(Messages messages) {
        this.messages = messages;
    }

    public void registerRecipe(Plugin plugin) {
        ItemStack result = create();
        result.setAmount(FROM_ONE_RECIPE);
        CustomShapedRecipe.of()
                .key("ship_rocket")
                .shape(" I ", "PGP", " G ")
                .ingredient('I', Material.IRON_INGOT)
                .ingredient('P', Material.PAPER)
                .ingredient('G', Material.GUNPOWDER)
                .result(result)
                .register(plugin);
    }

    public ItemStack create() {
        ItemStack item = ItemStack.of(MATERIAL);
        item.editMeta(meta -> {
            meta.displayName(this.messages.text("rocket.item.name").decoration(TextDecoration.ITALIC, false));
            meta.lore(this.messages.lines("rocket.item.description").stream()
                    .map(line -> line.decoration(TextDecoration.ITALIC, false))
                    .toList());
            meta.setItemModel(LOOK.getKey());
            // The pack replaces the look of items with this name
            CustomModelDataComponent look = meta.getCustomModelDataComponent();
            look.setStrings(List.of(KEY.asString()));
            meta.setCustomModelDataComponent(look);
            meta.getPersistentDataContainer().set(KEY, PersistentDataType.BOOLEAN, true);
        });
        return item;
    }

    public static boolean isRocket(@Nullable ItemStack item) {
        return item != null
                && item.getType() == MATERIAL
                && item.getPersistentDataContainer().has(KEY);
    }

    /** How many a player carries. */
    public static int count(Player player) {
        int count = 0;
        for (ItemStack item : player.getInventory().getContents()) {
            if (isRocket(item)) count += item.getAmount();
        }
        return count;
    }

    static void takeOne(Player player) {
        PlayerInventory inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            ItemStack item = inventory.getItem(slot);
            if (!isRocket(item)) continue;
            item.setAmount(item.getAmount() - 1);
            inventory.setItem(slot, item);
            return;
        }
    }
}
