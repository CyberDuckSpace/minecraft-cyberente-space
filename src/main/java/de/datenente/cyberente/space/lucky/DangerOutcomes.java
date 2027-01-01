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

import java.util.List;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.entity.Blaze;
import org.bukkit.entity.CaveSpider;
import org.bukkit.entity.Creeper;
import org.bukkit.entity.FallingBlock;
import org.bukkit.entity.LargeFireball;
import org.bukkit.entity.MagmaCube;
import org.bukkit.entity.Phantom;
import org.bukkit.entity.Silverfish;
import org.bukkit.entity.Skeleton;
import org.bukkit.entity.Spider;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.entity.Witch;
import org.bukkit.entity.Zombie;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

/** What can kill somebody who does not run or fight. */
final class DangerOutcomes {

    private static final int HOLE_DEPTH = 12;

    private DangerOutcomes() {}

    static List<LuckyOutcome> all() {
        return List.of(
                danger("tnt", opening -> {
                    for (int i = 0; i < 3; i++) {
                        opening.entity(TNTPrimed.class, opening.center(), tnt -> tnt.setFuseTicks(60));
                    }
                    opening.sound(Sound.ENTITY_TNT_PRIMED, 1f);
                }),
                danger(
                        "zombies",
                        opening -> opening.mobs(
                                Zombie.class,
                                4,
                                zombie -> zombie.getEquipment().setHelmet(ItemStack.of(Material.LEATHER_HELMET)))),
                danger("creepers", opening -> opening.mobs(Creeper.class, 2)),
                danger(
                        "charged-creeper",
                        opening -> opening.mobs(Creeper.class, 1, creeper -> creeper.setPowered(true))),
                danger("spider-riders", DangerOutcomes::spiderRiders),
                danger("silverfish", opening -> opening.mobs(Silverfish.class, 8)),
                danger("cave-spiders", opening -> opening.mobs(CaveSpider.class, 4)),
                danger("witch", opening -> opening.mobs(Witch.class, 1)),
                danger("magma-cube", opening -> opening.mobs(MagmaCube.class, 1, cube -> cube.setSize(4))),
                danger("phantoms", opening -> {
                    for (int i = 0; i < 3; i++) {
                        opening.entity(Phantom.class, opening.above(10, 5), phantom -> {
                            phantom.setPersistent(false);
                            phantom.setShouldBurnInDay(false);
                        });
                    }
                }),
                danger("poison", opening -> {
                    opening.effect(PotionEffectType.POISON, 8, 2);
                    opening.effect(PotionEffectType.HUNGER, 20, 2);
                }),
                danger("anvils", opening -> rain(opening, 6, 8, () -> anvil(opening))),
                danger("storm", opening -> rain(opening, 4, 20, () -> lightning(opening))),
                danger("gust", opening -> {
                    double angle = opening.random().nextDouble() * 2 * Math.PI;
                    opening.player().setVelocity(new Vector(Math.cos(angle) * 1.8, 0.6, Math.sin(angle) * 1.8));
                    opening.sound(Sound.ENTITY_BREEZE_WIND_BURST, 1f);
                }),
                LuckyOutcome.farOut("blazes", LuckyKind.DANGER, opening -> opening.mobs(Blaze.class, 2)),
                LuckyOutcome.farOut("lava", LuckyKind.DANGER, DangerOutcomes::lava),
                LuckyOutcome.farOut("trapdoor", LuckyKind.DANGER, DangerOutcomes::trapdoor),
                LuckyOutcome.farOut(
                        "meteors", LuckyKind.DANGER, opening -> rain(opening, 4, 15, () -> meteor(opening))));
    }

    private static LuckyOutcome danger(String id, LuckyOutcome.Effect effect) {
        return LuckyOutcome.everywhere(id, LuckyKind.DANGER, effect);
    }

    /** Again and again where the player is by then; running helps. */
    private static void rain(Opening opening, int count, int pause, Runnable drop) {
        for (int i = 1; i <= count; i++) opening.later(i * pause, drop);
    }

    private static void spiderRiders(Opening opening) {
        opening.mobs(
                Spider.class,
                2,
                spider -> opening.entity(Skeleton.class, spider.getLocation(), skeleton -> {
                    skeleton.setPersistent(false);
                    skeleton.getEquipment().setItemInMainHand(ItemStack.of(Material.BOW));
                    spider.addPassenger(skeleton);
                }));
    }

    /** It hurts and is gone. */
    private static void anvil(Opening opening) {
        opening.entity(FallingBlock.class, opening.above(12, 1), anvil -> {
            anvil.setBlockData(Material.ANVIL.createBlockData());
            anvil.setCancelDrop(true);
            anvil.setHurtEntities(true);
            anvil.setDamagePerBlock(1);
            anvil.setMaxDamage(10);
        });
    }

    private static void lightning(Opening opening) {
        Location place = opening.above(0, 3);
        opening.sound(Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 1.4f);
        opening.world().strikeLightning(place);
    }

    private static void meteor(Opening opening) {
        opening.entity(LargeFireball.class, opening.above(18, 3), fireball -> {
            fireball.setDirection(new Vector(0, -1, 0));
            fireball.setYield(2);
            fireball.setIsIncendiary(true);
        });
    }

    private static void lava(Opening opening) {
        Block middle = opening.block();
        opening.place(middle, Material.LAVA);
        opening.place(middle.getRelative(0, 1, 0), Material.LAVA);
    }

    /** The ground below the player goes. */
    private static void trapdoor(Opening opening) {
        Block feet = opening.player().getLocation().getBlock();
        opening.sound(Sound.BLOCK_PISTON_CONTRACT, 0.6f);
        opening.later(10, () -> {
            for (int x = -1; x <= 1; x++) {
                for (int z = -1; z <= 1; z++) {
                    for (int down = 1; down <= HOLE_DEPTH; down++) opening.dig(feet.getRelative(x, -down, z));
                }
            }
        });
    }
}
