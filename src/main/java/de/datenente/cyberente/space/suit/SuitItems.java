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
import de.datenente.cyberente.space.suit.improvements.ImprovementSet;
import de.datenente.cyberente.space.suit.modules.ModuleSet;
import de.datenente.cyberente.space.suit.modules.SuitModule;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.ItemAttributeModifiers;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.DyeColor;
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
 * The items of the space suit. Without the resource pack they look like the armor they are made from; the look of the pack
 * is only put on for wearers who have it ({@link #dress}), since a client shows nothing for armor textures it does not
 * know.
 */
public final class SuitItems {

    private static final NamespacedKey MARK = SpaceKeys.of("space_suit");

    private final Messages messages;

    private final SuitRules rules;

    public SuitItems(Messages messages, SuitRules rules) {
        this.messages = messages;
        this.rules = rules;
    }

    /** @param crystal a moon crystal: the suit needs a trip to the moon first */
    public void registerRecipes(Plugin plugin, ItemStack crystal) {
        for (SuitPiece piece : SuitPiece.values()) {
            for (SuitMaterial material : SuitMaterial.values()) registerRecipe(plugin, piece, material, crystal);
        }
    }

    private void registerRecipe(Plugin plugin, SuitPiece piece, SuitMaterial material, ItemStack crystal) {
        ShapedRecipe recipe = new ShapedRecipe(new NamespacedKey(plugin, material.id(piece)), create(piece, material));
        recipe.shape("WXW", "CNC", "W W");
        recipe.setIngredient('W', Material.WHITE_WOOL);
        recipe.setIngredient('X', piece.extra());
        recipe.setIngredient('C', new RecipeChoice.ExactChoice(crystal));
        // By material: also enchanted or damaged armor
        recipe.setIngredient('N', material.armor(piece));
        plugin.getServer().addRecipe(recipe);
    }

    public ItemStack create(SuitPiece piece, SuitMaterial material) {
        return upgrade(piece, ItemStack.of(material.armor(piece)));
    }

    /** The suit made from this armor; enchantments, damage, trim and a name from the anvil stay. */
    private ItemStack upgrade(SuitPiece piece, ItemStack armor) {
        ItemStack item = armor.asOne();
        addMiningBonus(piece, item);
        item.editPersistentDataContainer(data -> data.set(MARK, PersistentDataType.STRING, piece.name()));
        describe(piece, item);
        return item;
    }

    private static void addMiningBonus(SuitPiece piece, ItemStack item) {
        // Any own modifier replaces all of the material: the armor points have to be listed as well
        ItemAttributeModifiers.Builder modifiers = ItemAttributeModifiers.itemAttributes();
        ItemAttributeModifiers present = item.getData(DataComponentTypes.ATTRIBUTE_MODIFIERS);
        if (present != null) {
            present.modifiers()
                    .forEach(entry -> modifiers.addModifier(entry.attribute(), entry.modifier(), entry.getGroup()));
        }
        modifiers.addModifier(Attribute.BLOCK_BREAK_SPEED, piece.miningBonus());
        item.setData(DataComponentTypes.ATTRIBUTE_MODIFIERS, modifiers);
    }

    /**
     * What a suit becomes on the smithing table: of netherite now, but still with the protection of what it was before.
     * Other items stay as they are.
     */
    public ItemStack afterSmithing(ItemStack result) {
        SuitPiece piece = pieceOf(result);
        if (piece == null) return result;
        ItemStack item = result.clone();
        item.resetData(DataComponentTypes.ATTRIBUTE_MODIFIERS);
        addMiningBonus(piece, item);
        describe(piece, item);
        // The next slot event dresses it for its owner
        SuitLook.undress(item);
        return item;
    }

    // region Modules
    public static ModuleSet modulesOf(@Nullable ItemStack item) {
        return isSuit(item) ? ModuleSet.read(item.getPersistentDataContainer()) : ModuleSet.NONE;
    }

    /** How many modules this item can have; 0 if it is no suit. */
    public int slotsOf(@Nullable ItemStack item) {
        return materialOf(item).map(this.rules::slots).orElse(0);
    }

    /** The same suit with these modules. */
    public ItemStack withModules(ItemStack suit, ModuleSet modules) {
        ItemStack item = suit.clone();
        item.editPersistentDataContainer(modules::write);
        describe(pieceOf(item), item);
        return item;
    }

    public static ImprovementSet improvementsOf(@Nullable ItemStack item) {
        return isSuit(item) ? ImprovementSet.read(item.getPersistentDataContainer()) : ImprovementSet.NONE;
    }

    /** The same suit with these improvements. */
    public ItemStack withImprovements(ItemStack suit, ImprovementSet improvements) {
        ItemStack item = suit.clone();
        item.editPersistentDataContainer(improvements::write);
        describe(pieceOf(item), item);
        return item;
    }

    /** Whether somebody has paid for more than the bare suit: such a part must never be lost. */
    public static boolean isUpgraded(@Nullable ItemStack item) {
        return !modulesOf(item).isEmpty() || !improvementsOf(item).isEmpty();
    }
    // endregion

    // region Texts
    /** Name and texts, as the switch of the combat suits is now. */
    private void describe(@Nullable SuitPiece piece, ItemStack item) {
        SuitMaterial material = materialOf(item).orElse(null);
        if (piece == null || material == null) return;
        boolean isCombat = this.rules.isCombat();
        SuitLook.setCombat(item, isCombat);
        List<Component> lines = new ArrayList<>(this.messages.lines(
                material == SuitMaterial.NETHERITE ? "suit.item.lore" : "suit.item.lore-armor",
                Math.round(SuitPiece.MINING_BONUS * 100)));
        if (isCombat) lines.add(this.messages.text("suit.combat.effect", percent(material)));
        ModuleSet modules = modulesOf(item);
        if (!modules.isEmpty()) {
            lines.add(this.messages.text("suit.item.modules", modules.size(), slotsOf(item)));
            modules.modules().forEach((module, installed) -> lines.add(line(module, installed)));
        }
        ImprovementSet improvements = improvementsOf(item);
        if (isCombat && !improvements.isEmpty()) {
            lines.add(this.messages.text("suit.combat.improvements"));
            improvements
                    .levels()
                    .forEach((improvement, level) -> lines.add(this.messages.text(
                            "suit.combat.improvement", this.messages.text(improvement.nameKey()), level)));
        }
        Component name = isCombat
                ? this.messages.text(
                        "suit.combat.name", this.messages.text(piece.nameKey()), this.messages.text(material.nameKey()))
                : this.messages.text("suit.item." + piece.id());
        item.editMeta(meta -> {
            // Not the display name, that is the one from the anvil
            meta.itemName(name);
            meta.lore(lines.stream()
                    .map(line -> line.decoration(TextDecoration.ITALIC, false))
                    .toList());
        });
    }

    private long percent(SuitMaterial material) {
        return Math.round(this.rules.effect(material) * 100);
    }

    private Component line(SuitModule module, ModuleSet.Installed installed) {
        return this.messages.text(
                installed.isOn() ? "suit.item.module" : "suit.item.module-off",
                this.messages.text(module.nameKey()),
                SuitModule.numeral(installed.level()));
    }

    // endregion

    // region Durability
    /** Upgraded suits never break: at the last point the modules rest until the suit is repaired. */
    public static boolean isWornOut(ItemStack item) {
        return spareDurability(item) <= 0;
    }

    /** How often it can be damaged before only the last point is left. */
    static int spareDurability(ItemStack item) {
        Integer max = item.getData(DataComponentTypes.MAX_DAMAGE);
        if (max == null || item.hasData(DataComponentTypes.UNBREAKABLE)) return Integer.MAX_VALUE;
        return max - 1 - Objects.requireNonNullElse(item.getData(DataComponentTypes.DAMAGE), 0);
    }
    // endregion

    /**
     * What really comes out of a crafting grid whose recipe makes a part of the suit.
     *
     * @return the armor from the grid as suit; {@code null} if it is one already
     */
    public @Nullable ItemStack craft(ItemStack result, @Nullable ItemStack[] grid) {
        SuitPiece piece = pieceOf(result);
        if (piece == null) return result;
        for (ItemStack ingredient : grid) {
            if (ingredient == null || ingredient.getType() != result.getType()) continue;
            return isSuit(ingredient) ? null : upgrade(piece, ingredient);
        }
        return result;
    }

    /** The part of the suit this item is. */
    public static @Nullable SuitPiece pieceOf(@Nullable ItemStack item) {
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

    /** What this part of a suit is made from; empty for all other items. */
    public static Optional<SuitMaterial> materialOf(@Nullable ItemStack item) {
        SuitPiece piece = pieceOf(item);
        return piece == null ? Optional.empty() : SuitMaterial.of(piece, item.getType());
    }

    /** Whether it is a suit that is not made of netherite. */
    public static boolean isOtherArmor(@Nullable ItemStack item) {
        SuitPiece piece = pieceOf(item);
        return piece != null && item.getType() != piece.armor();
    }

    // region Look
    /**
     * Gives a part of the suit the look of the resource pack or takes it away.
     *
     * @return whether the item changed; other items never do
     */
    public static boolean dress(@Nullable ItemStack item, boolean packLook) {
        SuitPiece piece = pieceOf(item);
        return piece != null
                && materialOf(item)
                        .filter(material -> SuitLook.dress(item, piece, material, packLook))
                        .isPresent();
    }

    /** Whether suits are combat suits now. */
    public boolean isCombat() {
        return this.rules.isCombat();
    }

    /** The color of accents and visor; empty for the usual one. */
    public static Optional<DyeColor> colorOf(ItemStack suit) {
        return SuitLook.color(suit);
    }

    /** The same suit in another color, see {@link #dress}. */
    public ItemStack withColor(ItemStack suit, @Nullable DyeColor color) {
        ItemStack item = suit.clone();
        SuitLook.setColor(item, color);
        return item;
    }

    /**
     * Whether name, texts and look are from before the combat suits were switched on or off; then {@link #upToDate} has
     * the new ones.
     */
    boolean isOutdated(ItemStack suit) {
        return SuitLook.isCombat(suit) != this.rules.isCombat();
    }

    ItemStack upToDate(ItemStack suit) {
        ItemStack item = suit.clone();
        describe(pieceOf(item), item);
        return item;
    }
    // endregion
}
