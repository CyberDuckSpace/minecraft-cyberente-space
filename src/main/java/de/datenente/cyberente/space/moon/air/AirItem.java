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
package de.datenente.cyberente.space.moon.air;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.SpaceKeys;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

/** One of the {@link AirItems}: a block of Minecraft with a mark, so the plain block never becomes part of a device. */
public final class AirItem {

    private final Messages messages;
    private final String id;
    private final Material material;
    private final String nameKey;
    private final String loreKey;
    private final NamespacedKey key;

    AirItem(Messages messages, String id, Material material, String nameKey, String loreKey) {
        this.messages = messages;
        this.id = id;
        this.material = material;
        this.nameKey = nameKey;
        this.loreKey = loreKey;
        this.key = SpaceKeys.of(id);
    }

    /** The name in {@code /item}. */
    public String id() {
        return this.id;
    }

    public ItemStack create(int amount) {
        ItemStack item = ItemStack.of(this.material, amount);
        item.editMeta(meta -> {
            meta.displayName(this.messages.text(this.nameKey).decoration(TextDecoration.ITALIC, false));
            meta.lore(this.messages.lines(this.loreKey).stream()
                    .map(line -> line.decoration(TextDecoration.ITALIC, false))
                    .toList());
            meta.setEnchantmentGlintOverride(true);
            meta.getPersistentDataContainer().set(this.key, PersistentDataType.BOOLEAN, true);
        });
        return item;
    }

    public boolean matches(ItemStack item) {
        return item.getType() == this.material
                && item.getPersistentDataContainer().has(this.key);
    }
}
