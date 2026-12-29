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
package de.datenente.cyberente.space.suit;

import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.suit.modules.SuitModule;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.CustomModelData;
import io.papermc.paper.datacomponent.item.DyedItemColor;
import io.papermc.paper.datacomponent.item.Equippable;
import io.papermc.paper.datacomponent.item.ItemArmorTrim;
import io.papermc.paper.datacomponent.item.TooltipDisplay;
import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;
import net.kyori.adventure.key.Key;
import org.bukkit.DyeColor;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.trim.ArmorTrim;
import org.bukkit.inventory.meta.trim.TrimMaterial;
import org.bukkit.inventory.meta.trim.TrimPattern;
import org.bukkit.persistence.PersistentDataType;
import org.jspecify.annotations.Nullable;

/**
 * How a part of a suit looks. With the resource pack it is the space suit or the combat suit with accents and visor in the
 * chosen color. A client without the pack shows nothing for armor textures it does not know, so there it stays the armor
 * it is made from: leather in the color, all other armor with a trim that comes close to it.
 */
final class SuitLook {

    private static final NamespacedKey COMBAT = SpaceKeys.of("suit_combat");
    private static final NamespacedKey COLOR = SpaceKeys.of("suit_color");

    /** What {@link #tint} has put on the item: {@link #PACK} or {@link #PLAIN} and the color. */
    private static final NamespacedKey TINT = SpaceKeys.of("suit_tint");

    private static final String PACK = "pack:";
    private static final String PLAIN = "plain:";

    private SuitLook() {}

    // region What it should look like
    static boolean isCombat(ItemStack item) {
        return item.getPersistentDataContainer().has(COMBAT);
    }

    static void setCombat(ItemStack item, boolean combat) {
        item.editPersistentDataContainer(data -> {
            if (combat) data.set(COMBAT, PersistentDataType.BOOLEAN, true);
            else data.remove(COMBAT);
        });
    }

    /** Empty for the one of the resource pack. */
    static Optional<DyeColor> color(ItemStack item) {
        String name = item.getPersistentDataContainer().get(COLOR, PersistentDataType.STRING);
        return Arrays.stream(DyeColor.values())
                .filter(color -> id(color).equals(name))
                .findFirst();
    }

    static void setColor(ItemStack item, @Nullable DyeColor color) {
        item.editPersistentDataContainer(data -> {
            if (color == null) data.remove(COLOR);
            else data.set(COLOR, PersistentDataType.STRING, id(color));
        });
    }

    /** Also in the messages and in the resource pack. */
    static String id(DyeColor color) {
        return color.name().toLowerCase(Locale.ROOT);
    }
    // endregion

    /** @return whether the item changed */
    static boolean dress(ItemStack item, SuitPiece piece, SuitMaterial material, boolean packLook) {
        boolean isCombat = isCombat(item);
        String color = isCombat ? color(item).map(SuitLook::id).orElse(null) : null;
        boolean isTinted = tint(item, material, color == null ? null : (packLook ? PACK : PLAIN) + color);
        return shape(item, piece, material, packLook, isCombat) || isTinted;
    }

    // region Shape
    private static boolean shape(
            ItemStack item, SuitPiece piece, SuitMaterial material, boolean packLook, boolean isCombat) {
        Key present = item.getData(DataComponentTypes.ITEM_MODEL);
        if (!packLook || (material.isCombatOnly() && !isCombat)) return isOurs(present) && undress(item);
        boolean hasBackpack = SuitItems.modulesOf(item).level(SuitModule.BACKPACK) > 0;
        Key model =
                isCombat ? material.combatModel(piece, hasBackpack) : SuitPiece.key(material.id(piece), hasBackpack);
        if (model.equals(present)) return false;
        Key worn = isCombat ? material.combatWorn(hasBackpack) : material.worn(hasBackpack);
        Equippable armor = item.getType().getDefaultData(DataComponentTypes.EQUIPPABLE);
        item.setData(DataComponentTypes.ITEM_MODEL, model);
        item.setData(DataComponentTypes.EQUIPPABLE, armor.toBuilder().assetId(worn));
        return true;
    }

    private static boolean isOurs(@Nullable Key model) {
        return model != null && model.namespace().equals(COMBAT.namespace());
    }

    static boolean undress(ItemStack item) {
        item.resetData(DataComponentTypes.ITEM_MODEL);
        item.resetData(DataComponentTypes.EQUIPPABLE);
        return true;
    }
    // endregion

    // region Color
    /** @param wanted as it is saved; null for none */
    private static boolean tint(ItemStack item, SuitMaterial material, @Nullable String wanted) {
        String present = item.getPersistentDataContainer().get(TINT, PersistentDataType.STRING);
        if (present == null ? wanted == null : present.equals(wanted)) return false;
        if (present != null) wash(item, colorOf(present));
        if (wanted != null) paint(item, material, wanted);
        item.editPersistentDataContainer(data -> {
            if (wanted == null) data.remove(TINT);
            else data.set(TINT, PersistentDataType.STRING, wanted);
        });
        return true;
    }

    private static DyeColor colorOf(String tint) {
        return DyeColor.valueOf(tint.substring(tint.indexOf(':') + 1).toUpperCase(Locale.ROOT));
    }

    private static void paint(ItemStack item, SuitMaterial material, String wanted) {
        DyeColor color = colorOf(wanted);
        boolean isPack = wanted.startsWith(PACK);
        TooltipDisplay.Builder hidden = TooltipDisplay.tooltipDisplay();
        if (isPack || material == SuitMaterial.LEATHER) {
            item.setData(DataComponentTypes.DYED_COLOR, DyedItemColor.dyedItemColor(color.getColor()));
            hidden.addHiddenComponents(DataComponentTypes.DYED_COLOR);
        } else if (!item.hasData(DataComponentTypes.TRIM)) {
            // Not over one of the player
            item.setData(DataComponentTypes.TRIM, ItemArmorTrim.itemArmorTrim(trim(color)));
            hidden.addHiddenComponents(DataComponentTypes.TRIM);
        }
        // Bedrock cannot color items of ours: the pack has one for each color
        if (isPack) {
            item.setData(
                    DataComponentTypes.CUSTOM_MODEL_DATA,
                    CustomModelData.customModelData().addString(id(color)));
        }
        item.setData(DataComponentTypes.TOOLTIP_DISPLAY, hidden);
    }

    /** What the player has changed since then stays. */
    private static void wash(ItemStack item, DyeColor color) {
        DyedItemColor dye = item.getData(DataComponentTypes.DYED_COLOR);
        if (dye != null && dye.color().equals(color.getColor())) item.resetData(DataComponentTypes.DYED_COLOR);
        ItemArmorTrim trim = item.getData(DataComponentTypes.TRIM);
        if (trim != null && trim.armorTrim().equals(trim(color))) item.resetData(DataComponentTypes.TRIM);
        item.resetData(DataComponentTypes.CUSTOM_MODEL_DATA);
        item.resetData(DataComponentTypes.TOOLTIP_DISPLAY);
    }

    private static ArmorTrim trim(DyeColor color) {
        TrimMaterial material = switch (color) {
            case WHITE -> TrimMaterial.QUARTZ;
            case LIGHT_GRAY -> TrimMaterial.IRON;
            case GRAY, BLACK -> TrimMaterial.NETHERITE;
            case ORANGE -> TrimMaterial.RESIN;
            case BROWN -> TrimMaterial.COPPER;
            case RED -> TrimMaterial.REDSTONE;
            case YELLOW -> TrimMaterial.GOLD;
            case LIME, GREEN -> TrimMaterial.EMERALD;
            case CYAN, LIGHT_BLUE -> TrimMaterial.DIAMOND;
            case BLUE -> TrimMaterial.LAPIS;
            case MAGENTA, PINK, PURPLE -> TrimMaterial.AMETHYST;
        };
        return new ArmorTrim(material, TrimPattern.BOLT);
    }
    // endregion
}
