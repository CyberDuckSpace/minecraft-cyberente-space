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
package de.datenente.cyberente.space.lucky;

import java.util.ArrayList;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.Chest;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Chicken;
import org.bukkit.entity.Cow;
import org.bukkit.entity.Sheep;
import org.bukkit.inventory.ItemStack;
import org.bukkit.loot.LootTables;
import org.bukkit.potion.PotionEffectType;

/** What is nice: items, animals, a bridge. */
final class GoodOutcomes {

    private static final int BRIDGE_LENGTH = 18;

    private static final List<Material> RAINBOW = List.of(
            Material.RED_STAINED_GLASS,
            Material.ORANGE_STAINED_GLASS,
            Material.YELLOW_STAINED_GLASS,
            Material.LIME_STAINED_GLASS,
            Material.LIGHT_BLUE_STAINED_GLASS,
            Material.PURPLE_STAINED_GLASS);

    private GoodOutcomes() {}

    static List<LuckyOutcome> all() {
        return List.of(
                good("bricks", opening -> {
                    opening.drop(Material.WHITE_WOOL, 32);
                    opening.drop(Material.OAK_PLANKS, 32);
                }),
                good("workshop", opening -> {
                    opening.drop(Material.CRAFTING_TABLE, 1);
                    opening.drop(Material.FURNACE, 1);
                    opening.drop(Material.OAK_LOG, 16);
                    opening.drop(Material.COAL, 8);
                }),
                good("tools", opening -> {
                    opening.drop(Material.IRON_PICKAXE, 1);
                    opening.drop(Material.IRON_AXE, 1);
                    opening.drop(Material.SHEARS, 1);
                }),
                good("armor", opening -> {
                    opening.drop(Material.IRON_HELMET, 1);
                    opening.drop(Material.IRON_CHESTPLATE, 1);
                    opening.drop(Material.IRON_LEGGINGS, 1);
                    opening.drop(Material.IRON_BOOTS, 1);
                }),
                good("sword", opening -> opening.drop(sword())),
                good("bow", opening -> {
                    opening.drop(Material.BOW, 1);
                    opening.drop(Material.SHIELD, 1);
                    opening.drop(Material.ARROW, 32);
                }),
                good("feast", opening -> {
                    opening.drop(Material.COOKED_BEEF, 12);
                    opening.drop(Material.GOLDEN_CARROT, 6);
                    opening.drop(Material.CAKE, 1);
                }),
                good("treasure", opening -> {
                    opening.drop(Material.DIAMOND, 3);
                    opening.drop(Material.GOLD_INGOT, 6);
                    opening.drop(Material.IRON_INGOT, 8);
                }),
                good("garden", opening -> {
                    opening.drop(Material.DIRT, 16);
                    opening.drop(Material.CHERRY_SAPLING, 2);
                    opening.drop(Material.WHEAT_SEEDS, 8);
                    opening.drop(Material.BONE_MEAL, 16);
                    opening.drop(Material.WATER_BUCKET, 1);
                }),
                good("pearls", opening -> {
                    opening.drop(Material.ENDER_PEARL, 4);
                    opening.drop(Material.GOLDEN_APPLE, 1);
                }),
                good("farm", opening -> {
                    opening.mobs(Cow.class, 2);
                    opening.mobs(Sheep.class, 2);
                    opening.mobs(Chicken.class, 3);
                }),
                good(
                        "more",
                        opening -> opening.drop(opening.luckyItem().create().asQuantity(3))),
                good("hero", opening -> {
                    opening.effect(PotionEffectType.REGENERATION, 20, 2);
                    opening.effect(PotionEffectType.HASTE, 120, 2);
                    opening.effect(PotionEffectType.SPEED, 120, 1);
                    opening.sound(Sound.ENTITY_PLAYER_LEVELUP, 1f);
                }),
                good("bridge", GoodOutcomes::bridge),
                LuckyOutcome.farOut("chest", LuckyKind.GOOD, GoodOutcomes::chest));
    }

    private static LuckyOutcome good(String id, LuckyOutcome.Effect effect) {
        return LuckyOutcome.everywhere(id, LuckyKind.GOOD, effect);
    }

    private static ItemStack sword() {
        ItemStack sword = ItemStack.of(Material.DIAMOND_SWORD);
        sword.addEnchantment(Enchantment.SHARPNESS, 3);
        sword.addEnchantment(Enchantment.KNOCKBACK, 1);
        return sword;
    }

    /** As high as the ground, in the direction the player looks. */
    private static void bridge(Opening opening) {
        List<Material> row = new ArrayList<>();
        for (int i = 0; i < BRIDGE_LENGTH; i++) row.add(RAINBOW.get(i % RAINBOW.size()));
        opening.row(
                opening.block().getRelative(BlockFace.DOWN), opening.player().getFacing(), row);
    }

    private static void chest(Opening opening) {
        Block place = opening.block();
        opening.place(place, Material.CHEST);
        if (!(place.getState() instanceof Chest chest)) return;
        chest.setLootTable(LootTables.SIMPLE_DUNGEON.getLootTable());
        chest.update();
    }
}
