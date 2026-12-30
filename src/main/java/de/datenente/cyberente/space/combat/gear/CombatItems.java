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
package de.datenente.cyberente.space.combat.gear;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.missions.gear.Gear;
import de.datenente.cyberente.space.missions.gear.Tool;
import de.datenente.cyberente.utils.CustomShapedRecipe;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.BlocksAttacks;
import io.papermc.paper.datacomponent.item.FoodProperties;
import io.papermc.paper.datacomponent.item.ItemAttributeModifiers;
import io.papermc.paper.datacomponent.item.UseCooldown;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import io.papermc.paper.registry.keys.tags.DamageTypeTagKeys;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.meta.components.CustomModelDataComponent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.jspecify.annotations.Nullable;

/** Makes the {@link CombatItem}s with the values of {@link CombatConfig}. */
final class CombatItems {

    private static final int RATIONS_FROM_ONE_RECIPE = 8;
    private static final int MED_KIT_STACK = 16;

    /** The game shows the damage of a weapon only under this name as one number. */
    private static final NamespacedKey BASE_DAMAGE = NamespacedKey.minecraft("base_attack_damage");

    /** What a player does without a weapon. */
    private static final double BARE_HAND = 1;

    private final Messages messages;
    private final CombatConfig config;

    CombatItems(Messages messages, CombatConfig config) {
        this.messages = messages;
        this.config = config;
    }

    ItemStack create(CombatItem kind) {
        return upgrade(kind, ItemStack.of(kind.material()));
    }

    /** For a mission: players can have their own one. */
    Tool asTool(CombatItem kind, String run) {
        return new Tool(
                kind.id(),
                name(kind),
                kind::is,
                () -> upgrade(kind, Gear.create(kind.material(), run, name(kind), lore(kind), null)));
    }

    /** Made from this item: enchantments, damage and a name from the anvil stay. */
    private ItemStack upgrade(CombatItem kind, ItemStack ingredient) {
        ItemStack item = ingredient.asOne();
        item.editMeta(meta -> {
            // Not the display name, that is the one from the anvil
            meta.itemName(name(kind));
            meta.lore(upright(lore(kind)));
            // The pack replaces the look of items with this name; without it the item keeps its own
            CustomModelDataComponent look = meta.getCustomModelDataComponent();
            look.setStrings(List.of(kind.key().asString()));
            meta.setCustomModelDataComponent(look);
            meta.getPersistentDataContainer().set(kind.key(), PersistentDataType.BOOLEAN, true);
        });
        switch (kind) {
            case BLADE -> sharpen(item, 0);
            case SHIELD -> harden(item);
            case RATION -> fill(item);
            case MED_KIT -> prepare(kind, item);
        }
        return item;
    }

    /**
     * The same blade with other levels.
     *
     * @param levels as a line of the lore
     * @param more damage than usual
     */
    ItemStack improve(ItemStack blade, Component levels, double more) {
        ItemStack better = blade.clone();
        List<Component> lines = new ArrayList<>(lore(CombatItem.BLADE));
        lines.add(levels);
        better.lore(upright(lines));
        sharpen(better, more);
        return better;
    }

    private static List<Component> upright(List<Component> lines) {
        return lines.stream()
                .map(line -> line.decoration(TextDecoration.ITALIC, false))
                .toList();
    }

    private Component name(CombatItem kind) {
        return this.messages.text(kind.nameKey());
    }

    private List<Component> lore(CombatItem kind) {
        CombatConfig.MedKit medKit = this.config.medKit();
        return kind == CombatItem.MED_KIT
                ? this.messages.lines(kind.loreKey(), hearts(medKit.heal()), medKit.cooldownSeconds())
                : this.messages.lines(kind.loreKey());
    }

    /** Two points are one heart; without a needless ".0". */
    static String hearts(double points) {
        double hearts = points / 2;
        return hearts == Math.rint(hearts) ? String.valueOf((long) hearts) : String.valueOf(hearts);
    }

    // region Values
    /** @param more damage than usual */
    private void sharpen(ItemStack item, double more) {
        ItemAttributeModifiers.Builder modifiers = ItemAttributeModifiers.itemAttributes();
        ItemAttributeModifiers present = item.getData(DataComponentTypes.ATTRIBUTE_MODIFIERS);
        if (present != null) {
            present.modifiers().stream()
                    .filter(entry -> !entry.modifier().getKey().equals(BASE_DAMAGE))
                    .forEach(entry -> modifiers.addModifier(entry.attribute(), entry.modifier(), entry.getGroup()));
        }
        modifiers.addModifier(
                Attribute.ATTACK_DAMAGE,
                new AttributeModifier(
                        BASE_DAMAGE,
                        this.config.blade().damage() + more - BARE_HAND,
                        AttributeModifier.Operation.ADD_NUMBER,
                        EquipmentSlotGroup.MAINHAND));
        item.setData(DataComponentTypes.ATTRIBUTE_MODIFIERS, modifiers);
    }

    /** As a normal shield, but only what also goes through armor goes through it: a laser does not. */
    private void harden(ItemStack item) {
        item.setData(DataComponentTypes.MAX_DAMAGE, this.config.shieldDurability());
        BlocksAttacks usual = Material.SHIELD.getDefaultData(DataComponentTypes.BLOCKS_ATTACKS);
        if (usual == null) return;
        item.setData(
                DataComponentTypes.BLOCKS_ATTACKS,
                BlocksAttacks.blocksAttacks()
                        .blockDelaySeconds(usual.blockDelaySeconds())
                        .disableCooldownScale(usual.disableCooldownScale())
                        .damageReductions(usual.damageReductions())
                        .itemDamage(usual.itemDamage())
                        .bypassedBy(RegistryAccess.registryAccess()
                                .getRegistry(RegistryKey.DAMAGE_TYPE)
                                .getTag(DamageTypeTagKeys.BYPASSES_ARMOR))
                        .blockSound(usual.blockSound())
                        .disableSound(usual.disableSound()));
    }

    private void fill(ItemStack item) {
        CombatConfig.Ration ration = this.config.ration();
        item.setData(
                DataComponentTypes.FOOD,
                FoodProperties.food().nutrition(ration.food()).saturation((float) ration.saturation()));
    }

    /** It is not eaten, a click is enough: see {@link MedKitListener}. */
    private void prepare(CombatItem kind, ItemStack item) {
        item.unsetData(DataComponentTypes.FOOD);
        item.unsetData(DataComponentTypes.CONSUMABLE);
        item.setData(DataComponentTypes.MAX_STACK_SIZE, MED_KIT_STACK);
        // Its own group: other golden apples can still be eaten
        item.setData(
                DataComponentTypes.USE_COOLDOWN,
                UseCooldown.useCooldown(this.config.medKit().cooldownSeconds()).cooldownGroup(kind.key()));
    }
    // endregion

    // region Crafting
    /** @param crystal a moon crystal: they need a trip to the moon first */
    void registerRecipes(Plugin plugin, ItemStack crystal) {
        ShapedRecipe blade = recipe(plugin, CombatItem.BLADE);
        blade.shape("C", "S", "R");
        ShapedRecipe shield = recipe(plugin, CombatItem.SHIELD);
        shield.shape("GCG", "GSG", " R ");
        shield.setIngredient('G', Material.GLASS);
        for (ShapedRecipe recipe : List.of(blade, shield)) {
            recipe.setIngredient('C', new RecipeChoice.ExactChoice(crystal));
            recipe.setIngredient('R', Material.REDSTONE);
            // By material: also enchanted or damaged ones, see craft
            recipe.setIngredient('S', recipe == blade ? Material.IRON_SWORD : Material.SHIELD);
            plugin.getServer().addRecipe(recipe);
        }
        CustomShapedRecipe.of()
                .key("space_ration")
                .shape("BBB", "BCB", "BBB")
                .ingredient('B', Material.COOKED_BEEF)
                .ingredient('C', crystal)
                .result(create(CombatItem.RATION).asQuantity(RATIONS_FROM_ONE_RECIPE))
                .register(plugin);
        CustomShapedRecipe.of()
                .key("med_kit")
                .shape(" P ", "PAP", " C ")
                .ingredient('P', Material.PAPER)
                .ingredient('A', Material.GOLDEN_APPLE)
                .ingredient('C', crystal)
                .result(create(CombatItem.MED_KIT))
                .register(plugin);
    }

    private ShapedRecipe recipe(Plugin plugin, CombatItem kind) {
        return new ShapedRecipe(new NamespacedKey(plugin, kind.id()), create(kind));
    }

    /**
     * What really comes out of a crafting grid whose recipe makes one of these.
     *
     * @return made from the sword or shield in the grid; {@code null} if that is an energy blade or shield already
     */
    @Nullable ItemStack craft(ItemStack result, @Nullable ItemStack[] grid) {
        CombatItem kind = CombatItem.of(result).orElse(null);
        if (kind == null) return result;
        ItemStack used = null;
        for (ItemStack ingredient : grid) {
            if (ingredient == null || ingredient.getType() != kind.material()) continue;
            if (kind.is(ingredient) || Gear.isGear(ingredient)) return null;
            used = ingredient;
        }
        boolean keeps = kind == CombatItem.BLADE || kind == CombatItem.SHIELD;
        return keeps && used != null ? upgrade(kind, used) : result;
    }
    // endregion
}
