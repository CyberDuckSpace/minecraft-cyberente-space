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

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.SpaceKeys;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.Equippable;
import io.papermc.paper.datacomponent.item.ItemAttributeModifiers;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.jspecify.annotations.Nullable;

/**
 * The items of the space suit. Without the resource pack they look like netherite armor; the look of the pack is only
 * put on for wearers who have it ({@link #dress}), since a client shows nothing for armor textures it does not know.
 */
public final class SuitItems {

    private static final NamespacedKey MARK = SpaceKeys.of("space_suit");

    /** The armor texture in the resource pack. */
    private static final Key WORN = SpaceKeys.of("suit");

    private final Messages messages;

    public SuitItems(Messages messages) {
        this.messages = messages;
    }

    /** @param crystal a moon crystal: the suit needs a trip to the moon first */
    public void registerRecipes(Plugin plugin, ItemStack crystal) {
        for (SuitPiece piece : SuitPiece.values()) {
            ShapedRecipe recipe = new ShapedRecipe(new NamespacedKey(plugin, piece.id()), create(piece));
            recipe.shape("WXW", "CNC", "W W");
            recipe.setIngredient('W', Material.WHITE_WOOL);
            recipe.setIngredient('X', piece.extra());
            recipe.setIngredient('C', new RecipeChoice.ExactChoice(crystal));
            // By material: also enchanted or damaged armor
            recipe.setIngredient('N', piece.armor());
            plugin.getServer().addRecipe(recipe);
        }
    }

    public ItemStack create(SuitPiece piece) {
        return upgrade(piece, ItemStack.of(piece.armor()));
    }

    /** The suit made from this armor; enchantments, damage, trim and a name from the anvil stay. */
    private ItemStack upgrade(SuitPiece piece, ItemStack armor) {
        ItemStack item = armor.asOne();
        // Any own modifier replaces all of the material: the armor points have to be listed as well
        ItemAttributeModifiers.Builder modifiers = ItemAttributeModifiers.itemAttributes();
        ItemAttributeModifiers present = item.getData(DataComponentTypes.ATTRIBUTE_MODIFIERS);
        if (present != null) {
            present.modifiers()
                    .forEach(entry -> modifiers.addModifier(entry.attribute(), entry.modifier(), entry.getGroup()));
        }
        modifiers.addModifier(Attribute.BLOCK_BREAK_SPEED, piece.miningBonus());
        item.setData(DataComponentTypes.ATTRIBUTE_MODIFIERS, modifiers);
        item.editMeta(meta -> {
            // Not the display name, that is the one from the anvil
            meta.itemName(this.messages.text("suit.item." + piece.id()));
            meta.lore(this.messages.lines("suit.item.lore", Math.round(SuitPiece.MINING_BONUS * 100)).stream()
                    .map(line -> line.decoration(TextDecoration.ITALIC, false))
                    .toList());
            meta.getPersistentDataContainer().set(MARK, PersistentDataType.STRING, piece.name());
        });
        return item;
    }

    /**
     * What really comes out of a crafting grid whose recipe makes a part of the suit.
     *
     * @return the armor from the grid as suit; {@code null} if it is one already
     */
    public @Nullable ItemStack craft(ItemStack result, @Nullable ItemStack[] grid) {
        SuitPiece piece = pieceOf(result);
        if (piece == null) return result;
        for (ItemStack ingredient : grid) {
            if (ingredient == null || ingredient.getType() != piece.armor()) continue;
            return isSuit(ingredient) ? null : upgrade(piece, ingredient);
        }
        return result;
    }

    /** The part of the suit this item is. */
    private static @Nullable SuitPiece pieceOf(@Nullable ItemStack item) {
        if (item == null || item.isEmpty()) return null;
        String name = item.getPersistentDataContainer().get(MARK, PersistentDataType.STRING);
        for (SuitPiece piece : SuitPiece.values()) {
            if (piece.name().equals(name)) return piece;
        }
        return null;
    }

    public static boolean isSuit(@Nullable ItemStack item) {
        return pieceOf(item) != null;
    }

    /**
     * Gives a part of the suit the look of the resource pack or takes it away.
     *
     * @return whether the item changed; other items never do
     */
    public static boolean dress(@Nullable ItemStack item, boolean packLook) {
        SuitPiece piece = pieceOf(item);
        if (piece == null || packLook == piece.model().equals(item.getData(DataComponentTypes.ITEM_MODEL))) {
            return false;
        }
        if (!packLook) {
            item.resetData(DataComponentTypes.ITEM_MODEL);
            item.resetData(DataComponentTypes.EQUIPPABLE);
            return true;
        }
        Equippable netherite = piece.armor().getDefaultData(DataComponentTypes.EQUIPPABLE);
        item.setData(DataComponentTypes.ITEM_MODEL, piece.model());
        item.setData(DataComponentTypes.EQUIPPABLE, netherite.toBuilder().assetId(WORN));
        return true;
    }
}
