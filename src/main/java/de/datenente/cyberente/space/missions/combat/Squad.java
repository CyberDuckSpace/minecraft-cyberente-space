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
package de.datenente.cyberente.space.missions.combat;

import de.datenente.cyberente.space.guards.GuardModel;
import de.datenente.cyberente.space.life.MonsterKind;
import de.datenente.cyberente.space.missions.Leader;
import de.datenente.cyberente.space.missions.Planet;
import de.datenente.cyberente.space.missions.site.Site;
import java.util.List;
import java.util.function.Consumer;
import org.bukkit.Material;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.AbstractSkeleton;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Pillager;
import org.bukkit.entity.Skeleton;
import org.bukkit.entity.Vindicator;
import org.bukkit.entity.Zombie;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/** The enemies of missions: who they are, where they live and what they carry. */
public enum Squad {
    PIRATES(
            Planet.MOON,
            Leader.LUNA,
            Site.PIRATE_CAMP,
            "mission.enemy.pirate",
            "mission.goal.defeat-pirates",
            List.of(
                    new Member<>(Vindicator.class, pirate -> {
                        hold(pirate, Material.IRON_SWORD);
                        // With the axe they usually have it would be far more
                        attribute(pirate, Attribute.ATTACK_DAMAGE, 1);
                    }),
                    new Member<>(Pillager.class, pirate -> hold(pirate, Material.CROSSBOW)))),
    BANDITS(
            Planet.EARTH,
            Leader.GAIA,
            Site.PIRATE_CAMP,
            "mission.enemy.bandit",
            "mission.goal.defeat-bandits",
            List.of(
                    new Member<>(Pillager.class, bandit -> hold(bandit, Material.CROSSBOW)),
                    new Member<>(Vindicator.class, bandit -> {
                        hold(bandit, Material.STONE_SWORD);
                        attribute(bandit, Attribute.ATTACK_DAMAGE, 1);
                    }))),
    GUARDS(
            Planet.MARS,
            Leader.ARES,
            Site.GUARD_POST,
            "mission.enemy.guard",
            "mission.goal.defeat-guards",
            List.of(
                    new Member<>(Zombie.class, GuardModel.FIGHTER, guard -> {
                        hold(guard, Material.STONE_SWORD);
                        wear(guard, EquipmentSlot.HEAD, Material.IRON_HELMET);
                        wear(guard, EquipmentSlot.CHEST, Material.IRON_CHESTPLATE);
                        guard.setAdult();
                        guard.setShouldBurnInDay(false);
                        guard.setCanBreakDoors(false);
                        attribute(guard, Attribute.SPAWN_REINFORCEMENTS, 0);
                    }),
                    new Member<>(Skeleton.class, GuardModel.SHOOTER, guard -> {
                        hold(guard, Material.BOW);
                        wear(guard, EquipmentSlot.HEAD, Material.IRON_HELMET);
                        wear(guard, EquipmentSlot.CHEST, Material.CHAINMAIL_CHESTPLATE);
                        ((AbstractSkeleton) guard).setShouldBurnInDay(false);
                    }))),

    /** With the weapons of the raiders on Mars. */
    POACHERS(
            Planet.VERDANIA,
            Leader.SILVA,
            Site.POACHER_CAMP,
            "mission.enemy.poacher",
            "mission.goal.defeat-poachers",
            List.of(
                    new Member<>(Pillager.class, poacher -> MonsterKind.dressRaider(poacher, false)),
                    new Member<>(Pillager.class, poacher -> MonsterKind.dressRaider(poacher, true)))) {
        @Override
        double laser() {
            return LASER_DAMAGE;
        }
    };

    /** Like that of a raider (half hearts). */
    private static final double LASER_DAMAGE = 4;

    /**
     * @param model what it looks like with the resource pack
     * @param dress runs before the mob is in the world
     */
    record Member<T extends Mob>(Class<T> type, @Nullable GuardModel model, Consumer<T> dress) {

        private Member(Class<T> type, Consumer<T> dress) {
            this(type, null, dress);
        }
    }

    private final Planet planet;
    private final Leader leader;
    private final Site camp;
    private final String nameKey;
    private final String goalKey;
    private final List<Member<?>> members;

    Squad(Planet planet, Leader leader, Site camp, String nameKey, String goalKey, List<Member<?>> members) {
        this.planet = planet;
        this.leader = leader;
        this.camp = camp;
        this.nameKey = nameKey;
        this.goalKey = goalKey;
        this.members = members;
    }

    public Planet planet() {
        return this.planet;
    }

    Leader leader() {
        return this.leader;
    }

    Site camp() {
        return this.camp;
    }

    String nameKey() {
        return this.nameKey;
    }

    String goalKey() {
        return this.goalKey;
    }

    /** The damage of their laser (half hearts); 0 if they have none. */
    double laser() {
        return 0;
    }

    /** In turns, so every group has each kind. */
    Member<?> member(int index) {
        return this.members.get(Math.floorMod(index, this.members.size()));
    }

    // region Equipment
    private static void hold(Mob mob, Material weapon) {
        wear(mob, EquipmentSlot.HAND, weapon);
    }

    /** Nothing of it is ever dropped. */
    private static void wear(Mob mob, EquipmentSlot slot, Material material) {
        EntityEquipment equipment = mob.getEquipment();
        equipment.setItem(slot, ItemStack.of(material));
        equipment.setDropChance(slot, 0);
    }

    private static void attribute(Mob mob, Attribute attribute, double value) {
        AttributeInstance instance = mob.getAttribute(attribute);
        if (instance != null) instance.setBaseValue(value);
    }
    // endregion
}
