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
package de.datenente.cyberente.space.battery.charging;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.utils.CustomShapedRecipe;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.CustomModelData;
import io.papermc.paper.datacomponent.item.UseCooldown;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.jspecify.annotations.Nullable;

/** Charges a device wherever somebody is. It is used up. */
public final class EnergyCell {

    /** Of the item, the shop and the look in the resource pack. */
    public static final String ID = "energy_cell";

    /** Does nothing on its own; the modules of the suit are made of it, too. */
    private static final Material MATERIAL = Material.ECHO_SHARD;

    private static final int STACK = 16;
    private static final int FROM_ONE_RECIPE = 2;

    /** One click can arrive several times. */
    public static final int PAUSE_TICKS = 10;

    private EnergyCell() {}

    public static ItemStack item(Messages messages) {
        ItemStack item = ItemStack.of(MATERIAL);
        item.setData(DataComponentTypes.MAX_STACK_SIZE, STACK);
        item.setData(
                DataComponentTypes.CUSTOM_MODEL_DATA,
                CustomModelData.customModelData().addString(SpaceKeys.of(ID).asString()));
        // Its own group: else all other shards wait, too
        item.setData(
                DataComponentTypes.USE_COOLDOWN,
                UseCooldown.useCooldown(PAUSE_TICKS / 20f).cooldownGroup(SpaceKeys.of(ID)));
        item.editMeta(meta -> {
            meta.itemName(messages.text("battery.cell.name"));
            meta.lore(messages.lines("battery.cell.info").stream()
                    .map(line -> line.decoration(TextDecoration.ITALIC, false))
                    .toList());
            meta.getPersistentDataContainer().set(SpaceKeys.of(ID), PersistentDataType.BOOLEAN, true);
        });
        return item;
    }

    public static boolean is(@Nullable ItemStack item) {
        return item != null
                && item.getType() == MATERIAL
                && item.getPersistentDataContainer().has(SpaceKeys.of(ID));
    }

    /**
     * Those of cell and pad.
     *
     * @param crystal a moon crystal
     */
    public static void registerRecipes(Plugin plugin, Messages messages, ItemStack crystal) {
        CustomShapedRecipe.of()
                .key("energy_cell")
                .shape("CRC", "RMR", "CRC")
                .ingredient('C', Material.COPPER_INGOT)
                .ingredient('R', Material.REDSTONE)
                .ingredient('M', crystal)
                .result(item(messages).asQuantity(FROM_ONE_RECIPE))
                .register(plugin);
        CustomShapedRecipe.of()
                .key("charging_pad")
                .shape("GGG", "MDM", "IRI")
                .ingredient('G', Material.GLASS)
                .ingredient('M', crystal)
                .ingredient('D', Material.DIAMOND)
                .ingredient('I', Material.IRON_BLOCK)
                .ingredient('R', Material.REDSTONE_BLOCK)
                .result(ChargingPad.item(messages))
                .register(plugin);
    }
}
