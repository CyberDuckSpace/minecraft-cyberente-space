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
package de.datenente.cyberente.space.town.inventions;

import de.datenente.cyberente.space.SpaceKeys;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.jspecify.annotations.Nullable;

/**
 * As fast in the water as with the best depth strider. It is an attribute that is not saved with the player. Geyser tells
 * Bedrock nothing about that one, only about the enchantment: so the boots of Bedrock players have it as long as they work.
 * Everything on the player's thread, and as often as you like.
 */
final class WaterSpeed {

    static final NamespacedKey KEY = SpaceKeys.of("pond_boots");

    /** On boots that have the enchantment from here, not from their owner. */
    private static final NamespacedKey LENT = SpaceKeys.of("pond_boots_speed");

    private static final int BEST_LEVEL = 3;

    private WaterSpeed() {}

    /** @param isBedrock whether he plays through Geyser */
    static void start(Player player, boolean isBedrock) {
        AttributeInstance speed = player.getAttribute(Attribute.WATER_MOVEMENT_EFFICIENCY);
        if (speed != null && speed.getModifier(KEY) == null) {
            speed.addTransientModifier(new AttributeModifier(KEY, 1, AttributeModifier.Operation.ADD_NUMBER));
        }
        ItemStack boots = player.getInventory().getBoots();
        if (isBedrock) lend(boots);
        else clean(boots);
    }

    /** Also takes it from boots that he has taken off. */
    static void end(Player player) {
        AttributeInstance speed = player.getAttribute(Attribute.WATER_MOVEMENT_EFFICIENCY);
        if (speed != null) speed.removeModifier(KEY);
        for (ItemStack item : player.getInventory().getContents()) clean(item);
        clean(player.getItemOnCursor());
    }

    private static void lend(@Nullable ItemStack boots) {
        if (boots == null || boots.containsEnchantment(Enchantment.DEPTH_STRIDER)) return;
        boots.editPersistentDataContainer(data -> data.set(LENT, PersistentDataType.BOOLEAN, true));
        boots.addUnsafeEnchantment(Enchantment.DEPTH_STRIDER, BEST_LEVEL);
        boots.setData(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, false);
    }

    /** Whether it has the enchantment from here. */
    static boolean isLent(@Nullable ItemStack item) {
        return item != null
                && !item.isEmpty()
                && item.getPersistentDataContainer().has(LENT);
    }

    static void clean(@Nullable ItemStack item) {
        if (!isLent(item)) return;
        item.removeEnchantment(Enchantment.DEPTH_STRIDER);
        item.resetData(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE);
        item.editPersistentDataContainer(data -> data.remove(LENT));
    }
}
