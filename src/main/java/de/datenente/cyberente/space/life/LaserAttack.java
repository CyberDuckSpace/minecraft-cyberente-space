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

import com.destroystokyo.paper.entity.ai.Goal;
import com.destroystokyo.paper.entity.ai.GoalKey;
import com.destroystokyo.paper.entity.ai.GoalType;
import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.combat.HitRules;
import de.datenente.cyberente.space.combat.RegionRay;
import de.datenente.cyberente.space.moon.laser.LaserBolt;
import de.datenente.cyberente.space.moon.laser.LaserBolts;
import de.datenente.cyberente.space.sounds.SoundGroup;
import de.datenente.cyberente.space.tools.HandTool;
import java.util.EnumSet;
import java.util.Objects;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;
import org.jspecify.annotations.Nullable;

/**
 * How raiders fight: they keep their distance, aim for a moment, which is seen and heard, and shoot a red beam. It hits only
 * players; vehicles and blocks stay as they are.
 */
public final class LaserAttack implements Goal<Mob> {

    static final GoalKey<Mob> KEY = GoalKey.of(Mob.class, SpaceKeys.of("laser_attack"));

    /** Before the goals of the game that move the mob. */
    private static final int PRIORITY = 1;

    static final double RANGE = 24;

    /** They come closer until they are here (blocks). */
    private static final double NEAR = 14;

    private static final double SPEED = 1.0;

    /** It hits this far beside the line. */
    private static final double SIZE = 0.15;

    private static final LaserBolt.Look LOOK = new LaserBolt.Look(
            Material.RED_CONCRETE,
            0.07f,
            Material.RED_STAINED_GLASS,
            0.15f,
            1.3f,
            "laser_bolt_enemy",
            new Particle.DustOptions(Color.fromRGB(0xFF3030), 0.7f),
            0.7);

    private static final Particle.DustOptions CHARGE = new Particle.DustOptions(Color.fromRGB(0xFF3030), 1.2f);

    private final Mob mob;
    private final double damage;
    private final HitRules rules;
    private final LaserBolts bolts;
    private AimTimer timer;

    /** Where it will shoot, once that is fixed. */
    private @Nullable Vector aim;

    /** From now on this one shoots at its target. On its region, once it is in the world. */
    public static void teach(Mob mob, double damage, HitRules rules, LaserBolts bolts) {
        Bukkit.getMobGoals().addGoal(mob, PRIORITY, new LaserAttack(mob, damage, rules, bolts));
    }

    private LaserAttack(Mob mob, double damage, HitRules rules, LaserBolts bolts) {
        this.mob = mob;
        this.damage = damage;
        this.rules = rules;
        this.bolts = bolts;
        this.timer = new AimTimer(mob.getTicksLived());
    }

    @Override
    public boolean shouldActivate() {
        return this.mob.getTarget() instanceof Player player && player.isValid();
    }

    @Override
    public void start() {
        this.timer = new AimTimer(this.mob.getTicksLived());
        this.mob.setAggressive(true);
    }

    @Override
    public void stop() {
        this.mob.getPathfinder().stopPathfinding();
        this.mob.setAggressive(false);
        this.aim = null;
    }

    @Override
    public void tick() {
        if (!(this.mob.getTarget() instanceof Player target)) return;
        double distance = target.getLocation().distance(this.mob.getLocation());
        boolean canSee = distance <= RANGE && this.mob.hasLineOfSight(target);
        if (canSee && distance <= NEAR) this.mob.getPathfinder().stopPathfinding();
        else this.mob.getPathfinder().moveTo(target, SPEED);
        if (this.aim == null) this.mob.lookAt(target);
        switch (this.timer.next(this.mob.getTicksLived(), canSee)) {
            case BEGIN -> sound(Sound.BLOCK_BEACON_POWER_SELECT, 1.8f);
            case AIM, HOLD -> charge();
            case LOCK -> this.aim = towards(target);
            case SHOOT -> shoot();
            case WAIT -> this.aim = null;
        }
    }

    private Vector towards(Player target) {
        return target.getLocation()
                .add(0, target.getHeight() / 2, 0)
                .toVector()
                .subtract(this.mob.getEyeLocation().toVector());
    }

    private void charge() {
        Location muzzle = HandTool.muzzle(this.mob.getEyeLocation()).toLocation(this.mob.getWorld());
        this.mob.getWorld().spawnParticle(Particle.DUST, muzzle, 2, 0.05, 0.05, 0.05, 0, CHARGE);
    }

    private void shoot() {
        Vector way = Objects.requireNonNull(this.aim, "it aimed before");
        this.aim = null;
        Location eye = this.mob.getEyeLocation().setDirection(way);
        RegionRay ray = RegionRay.cast(
                eye, way, RANGE, SIZE, entity -> entity instanceof Player && this.rules.canHit(this.mob, entity));
        this.bolts.show(HandTool.muzzle(eye).toLocation(eye.getWorld()), ray.end(), LOOK);
        sound(Sound.ENTITY_BLAZE_SHOOT, 1.6f);
        if (ray.target() != null) this.rules.hurtByLaser(this.mob, ray.target(), this.damage);
    }

    private void sound(Sound sound, float pitch) {
        SoundGroup.WEAPONS.around(this.mob.getLocation(), sound, SoundCategory.HOSTILE, 0.8f, pitch);
    }

    @Override
    public GoalKey<Mob> getKey() {
        return KEY;
    }

    @Override
    public EnumSet<GoalType> getTypes() {
        return EnumSet.of(GoalType.MOVE, GoalType.LOOK);
    }
}
