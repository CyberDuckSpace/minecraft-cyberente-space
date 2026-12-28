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
package de.datenente.cyberente.space.gravity;

import de.datenente.cyberente.space.combat.HitRules;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.util.Vector;

/** The way of a flung monster until it hits something. It never gets into a protected zone. On its region. */
final class MobFlight {

    /** Then it is only falling. */
    private static final int MAX_TICKS = 60;

    /** A little upwards, or it would hit the ground at once (blocks per tick). */
    private static final double LIFT = 0.15;

    /** So close is a wall it has hit (blocks). */
    private static final double TOUCH = 0.05;

    private final HeldMobs mobs;
    private final Mob mob;
    private final LivingEntity attacker;
    private Vector place;
    private Vector speed;
    private int ticks;

    /** @param way where the attacker looks, length 1 */
    MobFlight(HeldMobs mobs, Mob mob, LivingEntity attacker, Vector way) {
        this.mobs = mobs;
        this.mob = mob;
        this.attacker = attacker;
        this.place = mob.getLocation().toVector();
        this.speed = way.clone().multiply(Impact.FLING_SPEED).add(new Vector(0, LIFT, 0));
    }

    /** Before the monster moves. @return false when it is over */
    boolean tick() {
        if (this.ticks++ == 0) return this.mobs.moves(this.mob, this.speed);
        Vector now = this.mob.getLocation().toVector();
        double damage = Impact.damage(this.speed, now.clone().subtract(this.place));
        if (damage > 0 && touches()) {
            hit(damage);
            return false;
        }
        if (this.ticks > MAX_TICKS || this.mob.isOnGround()) return false;
        this.place = now;
        this.speed = this.mob.getVelocity();
        return this.mobs.moves(this.mob, this.speed);
    }

    private boolean touches() {
        return this.mob.isOnGround()
                || this.mob.getWorld().hasCollisionsIn(this.mob.getBoundingBox().expand(TOUCH));
    }

    private void hit(double damage) {
        Location middle = this.mob.getLocation().add(0, this.mob.getHeight() / 2, 0);
        this.mob.getWorld().spawnParticle(Particle.CRIT, middle, 15, 0.3, 0.4, 0.3, 0.3);
        this.mob.getWorld().playSound(middle, Sound.ENTITY_PLAYER_ATTACK_KNOCKBACK, SoundCategory.PLAYERS, 1f, 0.7f);
        this.mob.setNoDamageTicks(0);
        // Who left or is in another region by now cannot get the credit
        boolean isThere = Bukkit.isOwnedByCurrentRegion(this.attacker) && this.attacker.isValid();
        if (isThere) HitRules.hurt(this.attacker, this.mob, damage);
        else this.mob.damage(damage);
    }
}
