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

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Bat;
import org.bukkit.entity.Chicken;
import org.bukkit.entity.Item;
import org.bukkit.entity.Sheep;
import org.bukkit.entity.Snowman;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

/** What only annoys: nobody is hurt and nothing is lost. */
final class PrankOutcomes {

    private static final int HOTBAR = 9;
    private static final int MIRAGE_TICKS = 100;

    /** The game makes a sheep with this name change its colors. */
    private static final String RAINBOW_NAME = "jeb_";

    private static final List<BlockFace> AROUND =
            List.of(BlockFace.SELF, BlockFace.UP, BlockFace.NORTH, BlockFace.EAST, BlockFace.SOUTH, BlockFace.WEST);

    private PrankOutcomes() {}

    static List<LuckyOutcome> all() {
        return List.of(
                prank("chicken-rain", opening -> {
                    for (int i = 0; i < 10; i++) {
                        opening.entity(Chicken.class, opening.above(8, 3), chicken -> chicken.setPersistent(false));
                    }
                }),
                prank("lift", opening -> {
                    opening.effect(PotionEffectType.LEVITATION, 4, 2);
                    opening.later(80, () -> opening.effect(PotionEffectType.SLOW_FALLING, 10, 1));
                }),
                prank("lights-out", opening -> {
                    opening.effect(PotionEffectType.BLINDNESS, 8, 1);
                    opening.effect(PotionEffectType.SLOWNESS, 8, 2);
                }),
                prank("pumpkin", PrankOutcomes::pumpkin),
                prank("cobweb", opening -> {
                    Block feet = opening.player().getLocation().getBlock();
                    AROUND.forEach(side -> opening.place(feet.getRelative(side), Material.COBWEB));
                }),
                prank("shuffle", opening -> shuffle(opening)),
                prank(
                        "fake-tnt",
                        opening -> opening.entity(TNTPrimed.class, opening.center(), tnt -> {
                            tnt.setFuseTicks(60);
                            tnt.setYield(0);
                        })),
                prank("bad-food", opening -> {
                    opening.drop(Material.POISONOUS_POTATO, 16);
                    opening.drop(Material.DEAD_BUSH, 1);
                }),
                prank("bats", opening -> opening.mobs(Bat.class, 12, bat -> bat.setGlowing(true))),
                prank("behind-you", opening -> {
                    opening.sound(Sound.ENTITY_CREEPER_PRIMED, 1f);
                    opening.later(40, () -> opening.sound(Sound.ENTITY_GHAST_SCREAM, 1f));
                }),
                prank("trampoline", opening -> {
                    opening.player().setVelocity(new Vector(0, 1.6, 0));
                    opening.effect(PotionEffectType.SLOW_FALLING, 10, 1);
                }),
                prank("snowman", opening -> {
                    opening.mobs(Snowman.class, 2);
                    opening.drop(Material.SNOWBALL, 16);
                }),
                prank(
                        "disco-sheep",
                        opening -> opening.mobs(Sheep.class, 2, sheep -> {
                            sheep.customName(Component.text(RAINBOW_NAME));
                            sheep.setCustomNameVisible(false);
                        })),
                prank("dizzy", opening -> opening.effect(PotionEffectType.NAUSEA, 12, 1)),
                prank("mirage", PrankOutcomes::mirage));
    }

    private static LuckyOutcome prank(String id, LuckyOutcome.Effect effect) {
        return LuckyOutcome.everywhere(id, LuckyKind.PRANK, effect);
    }

    private static void pumpkin(Opening opening) {
        PlayerInventory inventory = opening.player().getInventory();
        ItemStack helmet = inventory.getHelmet();
        if (helmet == null || helmet.isEmpty()) inventory.setHelmet(ItemStack.of(Material.CARVED_PUMPKIN));
        else opening.drop(Material.CARVED_PUMPKIN, 1);
    }

    private static void shuffle(Opening opening) {
        PlayerInventory inventory = opening.player().getInventory();
        ItemStack[] storage = inventory.getStorageContents();
        Collections.shuffle(Arrays.asList(storage).subList(0, HOTBAR), opening.random());
        inventory.setStorageContents(storage);
    }

    /** Diamonds nobody can pick up. */
    private static void mirage(Opening opening) {
        opening.entity(Item.class, opening.center(), item -> {
            item.setItemStack(ItemStack.of(Material.DIAMOND, 32));
            item.setCanPlayerPickup(false);
            item.setCanMobPickup(false);
            item.setVelocity(new Vector(0, 0.1, 0));
            opening.scheduler().runOnLater(item, item::remove, null, MIRAGE_TICKS);
        });
    }
}
