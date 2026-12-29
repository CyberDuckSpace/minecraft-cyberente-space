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

import de.datenente.cyberente.space.moon.MoonRules;
import java.util.EnumSet;
import java.util.Set;
import java.util.function.BooleanSupplier;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Zombie;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.CreatureSpawnEvent.SpawnReason;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

/**
 * The moon is dangerous through its meteoroids, not through monsters: of those that appear by themselves only a few weak ones
 * stay. Missions, commands and spawners are not touched.
 */
final class MoonMonsters implements Listener {

    /** The others shoot, explode or carry blocks away. */
    private static final Set<EntityType> WEAK = EnumSet.of(EntityType.ZOMBIE, EntityType.SPIDER);

    private static final double CROWD_RADIUS = 48;
    private static final int REGION_CHUNKS = 3;
    private static final double PERCENT = 100;

    private final LifeConfig.Moon settings;
    private final BooleanSupplier enabled;

    MoonMonsters(LifeConfig.Moon settings, BooleanSupplier enabled) {
        this.settings = settings;
        this.enabled = enabled;
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onSpawn(CreatureSpawnEvent event) {
        LivingEntity monster = event.getEntity();
        if (event.getSpawnReason() != SpawnReason.NATURAL || !(monster instanceof Enemy)) return;
        if (!MoonRules.isMoon(event.getLocation().getWorld()) || !this.enabled.getAsBoolean()) return;
        if (!WEAK.contains(monster.getType()) || isCrowded(event.getLocation())) event.setCancelled(true);
        else weaken(monster);
    }

    /** What belongs to another region cannot be counted, so there are none. */
    private boolean isCrowded(Location place) {
        return !Bukkit.isOwnedByCurrentRegion(place, REGION_CHUNKS)
                || place.getNearbyEntitiesByType(Enemy.class, CROWD_RADIUS).size() >= this.settings.maxMonstersNear();
    }

    private void weaken(LivingEntity monster) {
        double share = this.settings.strength() / PERCENT;
        multiply(monster, Attribute.MAX_HEALTH, share);
        multiply(monster, Attribute.ATTACK_DAMAGE, share);
        AttributeInstance health = monster.getAttribute(Attribute.MAX_HEALTH);
        if (health != null) monster.setHealth(health.getValue());
        if (!(monster instanceof Zombie zombie)) return;
        // A lost astronaut
        zombie.getEquipment().setItem(EquipmentSlot.HEAD, ItemStack.of(Material.GLASS), true);
        zombie.getEquipment().setDropChance(EquipmentSlot.HEAD, 0);
    }

    private static void multiply(LivingEntity monster, Attribute attribute, double share) {
        AttributeInstance instance = monster.getAttribute(attribute);
        if (instance != null) instance.setBaseValue(instance.getBaseValue() * share);
    }
}
