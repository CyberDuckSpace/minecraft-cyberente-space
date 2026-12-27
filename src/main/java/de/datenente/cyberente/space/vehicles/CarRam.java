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
package de.datenente.cyberente.space.vehicles;

import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.AbstractVillager;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.entity.Tameable;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.Vector;

/** The weapon of the battle car: hits mobs while driving and when the ram shoots forward. On the region of the car. */
final class CarRam {

    static final int COOLDOWN_TICKS = 20;

    /** The ram moves out and back in this time. */
    static final int STRIKE_TICKS = 6;

    static final double WIDTH = 2.2;
    static final double HEIGHT = 1.8;

    /** From the middle of the car to the middle of what it hits. */
    static final double BUMPER_DISTANCE = 1.4;

    static final double STRIKE_REACH = 2.0;
    static final double IMPACT_KNOCKBACK = 1.0;
    static final double STRIKE_KNOCKBACK = 1.5;

    private int cooldown;

    /** Counts down the cooldown and moves the ram; call every tick. */
    void tick() {
        if (this.cooldown > 0) this.cooldown--;
    }

    /** How far the ram is out: 0 = in, 1 = completely out. */
    float extension() {
        int ticks = COOLDOWN_TICKS - this.cooldown;
        if (this.cooldown == 0 || ticks >= STRIKE_TICKS) return 0f;
        return (float) Math.sin(Math.PI * (ticks + 1) / (STRIKE_TICKS + 1));
    }

    /**
     * Hurts what the car drives into.
     *
     * @param center the middle of the car on the ground
     * @param forward driving direction, length 1
     * @param movement how far the car moved in the last tick
     */
    void hitWhileDriving(Player driver, Location center, Vector forward, Vector movement) {
        double damage = RamDamage.ofImpact(movement.dot(forward));
        if (damage <= 0) return;
        // The way back to the last position, or fast cars jump over mobs
        BoundingBox area =
                bumper(center, forward).expandDirectional(movement.clone().multiply(-1));
        hit(driver, center, area, forward, damage, IMPACT_KNOCKBACK);
    }

    /** Shoots the ram forward, unless it is still moving back. */
    void strike(Player driver, Location center, Vector forward) {
        if (this.cooldown > 0) return;
        this.cooldown = COOLDOWN_TICKS;
        center.getWorld().playSound(center, Sound.BLOCK_PISTON_EXTEND, 1f, 0.9f);
        BoundingBox area =
                bumper(center, forward).expandDirectional(forward.clone().multiply(STRIKE_REACH));
        hit(driver, center, area, forward, RamDamage.STRIKE, STRIKE_KNOCKBACK);
    }

    static BoundingBox bumper(Location center, Vector forward) {
        Vector middle =
                center.toVector().add(forward.clone().multiply(BUMPER_DISTANCE)).add(new Vector(0, HEIGHT / 2, 0));
        return BoundingBox.of(middle, WIDTH / 2, HEIGHT / 2, WIDTH / 2);
    }

    private static void hit(
            Player driver, Location center, BoundingBox area, Vector forward, double damage, double knockback) {
        // Loot and experience belong to the driver
        DamageSource source = DamageSource.builder(DamageType.PLAYER_ATTACK)
                .withCausingEntity(driver)
                .withDirectEntity(driver)
                .build();
        boolean hitSomething = false;
        for (Entity entity : center.getWorld().getNearbyEntities(area, CarRam::isTarget)) {
            Mob mob = (Mob) entity;
            double health = mob.getHealth();
            mob.damage(damage, source);
            // Still protected from the last hit, or another plugin protects it
            if (mob.getHealth() >= health) continue;
            hitSomething = true;
            // The direction the hit comes from
            if (!mob.isDead()) mob.knockback(knockback, -forward.getX(), -forward.getZ());
        }
        if (hitSomething) center.getWorld().playSound(center, Sound.ENTITY_PLAYER_ATTACK_KNOCKBACK, 1f, 0.9f);
    }

    /** Pets, villagers and what the plugins need themselves (seats, invulnerable mobs) are safe; players are no mobs. */
    static boolean isTarget(Entity entity) {
        return entity instanceof Mob mob
                && !mob.isDead()
                && !mob.isInvulnerable()
                && !(mob instanceof AbstractVillager)
                && !(mob instanceof Tameable pet && pet.isTamed());
    }
}
