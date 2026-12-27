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
package de.datenente.cyberente.space.vehicles;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.utils.CustomShapedRecipe;
import io.papermc.paper.persistence.PersistentDataContainerView;
import java.util.List;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.components.CustomModelDataComponent;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.jspecify.annotations.Nullable;

/**
 * The UFO as item: a nether star with a mark in its PersistentDataContainer. Using it turns it into a {@link Ufo},
 * getting out gives it back. Only this class knows the key.
 */
public final class UfoItem {

    static final Material MATERIAL = Material.NETHER_STAR;

    /** The name of the look in the resource pack; without the pack the item is a star. */
    static final String LOOK = "cyberente:ufo";

    private final Messages messages;
    private final NamespacedKey key;

    public UfoItem(Messages messages) {
        this.messages = messages;
        this.key = SpaceKeys.of("ufo");
    }

    /** Everything for it can be found on the earth: the first flight starts there. */
    public void registerRecipe(Plugin plugin) {
        CustomShapedRecipe.of()
                .key("ufo")
                .shape(" G ", "IEI", "DRD")
                .ingredient('G', Material.GLASS)
                .ingredient('I', Material.IRON_BLOCK)
                .ingredient('E', Material.ENDER_PEARL)
                .ingredient('D', Material.DIAMOND)
                .ingredient('R', Material.REDSTONE_BLOCK)
                .result(create())
                .register(plugin);
    }

    public ItemStack create() {
        ItemStack item = ItemStack.of(MATERIAL);
        item.editMeta(meta -> {
            meta.displayName(this.messages.text("ufo.item.name").decoration(TextDecoration.ITALIC, false));
            meta.lore(this.messages.lines("ufo.item.description").stream()
                    .map(line -> line.decoration(TextDecoration.ITALIC, false))
                    .toList());
            // The pack replaces the item model of the star for items with this name
            meta.setEnchantmentGlintOverride(false);
            CustomModelDataComponent look = meta.getCustomModelDataComponent();
            look.setStrings(List.of(LOOK));
            meta.setCustomModelDataComponent(look);
            mark(meta.getPersistentDataContainer());
        });
        return item;
    }

    /** UFOs from before 0.2.4 have no picture in the inventory. */
    void renew(Inventory inventory) {
        ItemStack[] items = inventory.getContents();
        for (int slot = 0; slot < items.length; slot++) {
            if (!isUfo(items[slot]) || hasLook(items[slot])) continue;
            ItemStack renewed = create();
            renewed.setAmount(items[slot].getAmount());
            inventory.setItem(slot, renewed);
        }
    }

    private static boolean hasLook(ItemStack item) {
        return item.getItemMeta().getCustomModelDataComponent().getStrings().contains(LOOK);
    }

    public boolean isUfo(@Nullable ItemStack item) {
        return item != null && item.getType() == MATERIAL && isMarked(item.getPersistentDataContainer());
    }

    /** Makes a UFO of an item or an entity. */
    void mark(PersistentDataContainer container) {
        container.set(this.key, PersistentDataType.BOOLEAN, true);
    }

    boolean isMarked(PersistentDataContainerView container) {
        return container.has(this.key);
    }
}
