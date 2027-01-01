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
package de.datenente.cyberente.space.snacks;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.utils.CustomItem;
import de.datenente.cyberente.utils.CustomShapedRecipe;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.potion.PotionType;

/**
 * Breads and cola from the crafting table. They were in CyberEnte before: names, looks and keys never change, or those that
 * players already have would not stack and not be an ingredient any more.
 */
public final class SnackRecipes {

    /** Ids of the items, also the keys of their recipes. */
    static final List<String> IDS =
            List.of("half_bread", "quarter_bread", "rett_bread", "drill_bread", "bire_bread", "cola_potion");

    /** The switch of the recipes in CyberEnte, as long as it has them. */
    private static final String OLD_SWITCH = "recipes";

    private static final int COLA_TICKS = 20 * 10;
    private static final int COLA_AMPLIFIER = 2;

    private final Messages messages;

    public SnackRecipes(Messages messages) {
        this.messages = messages;
    }

    /** Whether CyberEnte is not updated yet and still registers them itself: then everything would be there twice. */
    public static boolean isInCyberEnte() {
        return Arrays.stream(de.datenente.cyberente.features.Feature.values())
                .anyMatch(feature -> feature.id().equals(OLD_SWITCH));
    }

    public static boolean isSnack(NamespacedKey recipe) {
        return IDS.stream().map(SpaceKeys::of).anyMatch(recipe::equals);
    }

    /**
     * Registers the recipes.
     *
     * @param owner CyberEnte: its name is in the keys
     * @return the items by their id
     */
    public Map<String, ItemStack> register(Plugin owner) {
        Map<String, ItemStack> items = new LinkedHashMap<>();

        ItemStack halfBread = bread("item.half-bread", "half_bread", 1);
        CustomShapedRecipe.of()
                .key("half_bread")
                .shape("   ", " B ", "   ")
                .ingredient('B', Material.BREAD)
                .result(halfBread)
                .register(owner);
        items.put("half_bread", halfBread);

        ItemStack quarterBread = bread("item.quarter-bread", "quarter_bread", 2);
        CustomShapedRecipe.of()
                .key("quarter_bread")
                .shape("   ", " H ", "   ")
                .ingredient('H', halfBread)
                .result(quarterBread)
                .register(owner);
        items.put("quarter_bread", quarterBread);

        ItemStack rettBread = bread("item.rett-bread", "rett_bread", 3);
        CustomShapedRecipe.of()
                .key("rett_bread")
                .shape("   ", " Q ", "   ")
                .ingredient('Q', quarterBread)
                .result(rettBread)
                .register(owner);
        items.put("rett_bread", rettBread);

        ItemStack drillBread = bread("item.drill-bread", "drill_bread", 4);
        CustomShapedRecipe.of()
                .key("drill_bread")
                .shape(" S ", " B ", "   ")
                .ingredient('S', Material.SUGAR)
                .ingredient('B', Material.BREAD)
                .result(drillBread)
                .register(owner);
        items.put("drill_bread", drillBread);

        ItemStack bireBread = bread("item.bire-bread", "bire_bread", 5);
        CustomShapedRecipe.of()
                .key("bire_bread")
                .shape(" A ", " B ", "   ")
                .ingredient('A', Material.APPLE)
                .ingredient('B', Material.BREAD)
                .result(bireBread)
                .register(owner);
        items.put("bire_bread", bireBread);

        items.put("cola_potion", registerCola(owner));
        return items;
    }

    private ItemStack registerCola(Plugin owner) {
        CustomItem cola = item(Material.POTION, this.messages.text("item.cola-potion"), "cola_potion", 1);
        cola.addCustomPotionEffect(new PotionEffect(PotionEffectType.SPEED, COLA_TICKS, COLA_AMPLIFIER), false);
        ItemStack colaPotion = cola.asItemStack();
        CustomShapedRecipe.of()
                .key("cola_potion")
                .shape(" S ", " P ", "   ")
                .ingredient('S', Material.SUGAR)
                .ingredient(
                        'P',
                        CustomItem.of(Material.POTION)
                                .potionType(PotionType.WATER)
                                .asItemStack())
                .result(colaPotion)
                .register(owner);
        return colaPotion;
    }

    private ItemStack bread(String nameKey, String id, int customModelData) {
        return item(Material.BREAD, this.messages.text(nameKey), id, customModelData)
                .asItemStack();
    }

    private static CustomItem item(Material material, Component name, String id, int customModelData) {
        CustomItem item = new CustomItem(material);
        item.displayName(name);
        item.itemModel(SpaceKeys.of(id));
        item.customModelData(customModelData);
        return item;
    }
}
