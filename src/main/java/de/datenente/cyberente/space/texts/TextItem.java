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
package de.datenente.cyberente.space.texts;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.utils.CustomShapedRecipe;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.CustomModelData;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

/** A floating text to put up. It is a sign, so everybody who protects a place against blocks also protects it against texts. */
final class TextItem {

    static final String ID = "floating_text";

    private static final Material MATERIAL = Material.OAK_SIGN;

    private TextItem() {}

    static ItemStack create(Messages messages) {
        ItemStack item = ItemStack.of(MATERIAL);
        item.setData(
                DataComponentTypes.CUSTOM_MODEL_DATA,
                CustomModelData.customModelData()
                        .addString(SpaceKeys.of(ID).asString())
                        .build());
        item.editMeta(meta -> {
            meta.itemName(messages.text("floating-text.name"));
            meta.lore(messages.lines("floating-text.about").stream()
                    .map(line -> line.decoration(TextDecoration.ITALIC, false))
                    .toList());
            meta.getPersistentDataContainer().set(SpaceKeys.of(ID), PersistentDataType.BOOLEAN, true);
        });
        return item;
    }

    static boolean is(ItemStack item) {
        return item.getType() == MATERIAL && item.getPersistentDataContainer().has(SpaceKeys.of(ID));
    }

    static void registerRecipe(Plugin plugin, Messages messages) {
        CustomShapedRecipe.of()
                .key(ID)
                .shape("F", "S")
                .ingredient('F', Material.FEATHER)
                .ingredient('S', MATERIAL)
                .result(create(messages))
                .register(plugin);
    }
}
