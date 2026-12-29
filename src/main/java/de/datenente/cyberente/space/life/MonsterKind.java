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
package de.datenente.cyberente.space.life;

import java.util.Locale;
import java.util.Optional;
import java.util.function.Consumer;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Husk;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Pillager;
import org.bukkit.entity.Spider;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.LeatherArmorMeta;

/** The monsters of Mars: the body of a mob of the game in clothes that everybody can see. */
public enum MonsterKind {
    RAIDER("life.monster.raider", Pillager.class, raider -> dressRaider(raider, false)),
    RAIDER_LEADER("life.monster.raider-leader", Pillager.class, leader -> {
        dressRaider(leader, true);
        attribute(leader, Attribute.SCALE, 1.15);
    }),
    DUST_RUNNER("life.monster.dust-runner", Spider.class, runner -> {
        attribute(runner, Attribute.SCALE, 0.75);
        attribute(runner, Attribute.MOVEMENT_SPEED, 0.38);
    }),
    BOULDER("life.monster.boulder", Husk.class, boulder -> {
        boulder.setAdult();
        boulder.setCanBreakDoors(false);
        attribute(boulder, Attribute.SPAWN_REINFORCEMENTS, 0);
        attribute(boulder, Attribute.SCALE, 1.7);
        attribute(boulder, Attribute.MOVEMENT_SPEED, 0.19);
        attribute(boulder, Attribute.KNOCKBACK_RESISTANCE, 1);
        attribute(boulder, Attribute.ATTACK_KNOCKBACK, 1.5);
        attribute(boulder, Attribute.STEP_HEIGHT, 1.1);
        EntityEquipment equipment = boulder.getEquipment();
        equipment.setItem(
                EquipmentSlot.HEAD, PackLook.of(Material.CHISELED_RED_SANDSTONE, PackLook.BOULDER_HEAD), true);
        equipment.setItem(EquipmentSlot.CHEST, stone(Material.LEATHER_CHESTPLATE), true);
        equipment.setItem(EquipmentSlot.LEGS, stone(Material.LEATHER_LEGGINGS), true);
        equipment.setItem(EquipmentSlot.FEET, stone(Material.LEATHER_BOOTS), true);
    });

    /** The colour of the ground there. */
    private static final Color SANDSTONE = Color.fromRGB(0xA5521F);

    private final String nameKey;
    private final Body<?> body;

    /** @param dress runs before the mob is in the world */
    private record Body<T extends Mob>(Class<T> type, Consumer<T> dress) {

        void dress(Mob mob) {
            this.dress.accept(this.type.cast(mob));
        }
    }

    <T extends Mob> MonsterKind(String nameKey, Class<T> type, Consumer<T> dress) {
        this.nameKey = nameKey;
        this.body = new Body<>(type, dress);
    }

    /** In the file and in {@code /summon}. */
    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    static Optional<MonsterKind> of(String id) {
        for (MonsterKind kind : values()) {
            if (kind.id().equals(id)) return Optional.of(kind);
        }
        return Optional.empty();
    }

    String nameKey() {
        return this.nameKey;
    }

    Class<? extends Mob> type() {
        return this.body.type();
    }

    boolean isShooter() {
        return this == RAIDER || this == RAIDER_LEADER;
    }

    /** Clothes and strength, before it is in the world. Nothing of what it wears is ever dropped. */
    void prepare(Mob mob, LifeConfig.Strength strength) {
        this.body.dress(mob);
        for (EquipmentSlot slot : new EquipmentSlot[] {
            EquipmentSlot.HAND, EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
        }) {
            mob.getEquipment().setDropChance(slot, 0);
        }
        attribute(mob, Attribute.MAX_HEALTH, strength.health());
        attribute(mob, Attribute.ATTACK_DAMAGE, strength.damage());
        mob.setHealth(strength.health());
    }

    // region Clothes
    /** The laser gun and a helmet. They are no raid and nobody's patrol. */
    public static void dressRaider(Pillager raider, boolean isLeader) {
        raider.setCanJoinRaid(false);
        raider.setPatrolLeader(false);
        ItemStack helmet = isLeader
                ? PackLook.of(Material.BLACK_STAINED_GLASS, PackLook.LEADER_HELMET)
                : PackLook.of(Material.RED_STAINED_GLASS, PackLook.RAIDER_HELMET);
        raider.getEquipment().setItem(EquipmentSlot.HEAD, helmet, true);
        raider.getEquipment().setItem(EquipmentSlot.HAND, PackLook.of(Material.BREEZE_ROD, PackLook.LASER_GUN), true);
    }

    private static ItemStack stone(Material armor) {
        ItemStack item = ItemStack.of(armor);
        item.editMeta(LeatherArmorMeta.class, meta -> meta.setColor(SANDSTONE));
        return item;
    }

    static void attribute(Mob mob, Attribute attribute, double value) {
        AttributeInstance instance = mob.getAttribute(attribute);
        if (instance != null) instance.setBaseValue(value);
    }
    // endregion
}
