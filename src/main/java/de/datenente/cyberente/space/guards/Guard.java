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
package de.datenente.cyberente.space.guards;

import de.datenente.cyberente.space.guards.GuardRoster.Duty;
import de.datenente.cyberente.space.guards.GuardShift.Phase;
import de.datenente.cyberente.space.guards.GuardShift.Situation;
import de.datenente.cyberente.space.guns.LaserShot;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.IronGolem;
import org.bukkit.entity.Mob;
import org.jspecify.annotations.Nullable;

/** One guard: comes out of the ground, shoots monsters and sinks again. Everything on the region of its figure. */
final class Guard {

    static final long STEP_TICKS = 2;

    /** Between two looks around (half a second). */
    private static final int LOOK_STEPS = 5;

    /** The gun of a guard is as fast as every other one. */
    private static final int SHOT_STEPS = Math.ceilDiv(LaserShot.COOLDOWN_TICKS, (int) STEP_TICKS);

    /** Between two bursts of particles while it moves. */
    private static final int DUST_STEPS = 2;

    /** First it turns to its target. */
    private static final int AIM_STEPS = 4;

    /** Shots it cannot take before it looks for another monster. */
    private static final int MAX_BLOCKED = 3;

    private final Guards guards;
    private final IronGolem figure;
    private final Location post;
    private final Duty duty;
    private final GuardShift shift = new GuardShift();

    private @Nullable Mob target;
    private double depth;
    private boolean isWatched = true;
    private int steps;
    private int untilShot = AIM_STEPS;
    private int blocked;

    /** @param post where it stands when it is out of the ground */
    Guard(Guards guards, IronGolem figure, Location post, Duty duty, Mob target) {
        this.guards = guards;
        this.figure = figure;
        this.post = post;
        this.duty = duty;
        this.target = target;
        this.depth = this.shift.depth();
    }

    static Location start(Location post) {
        return post.clone().subtract(0, GuardShift.DEPTH, 0);
    }

    IronGolem figure() {
        return this.figure;
    }

    Duty duty() {
        return this.duty;
    }

    void step() {
        if (!this.figure.isValid()) return;
        if (!this.guards.isEnabled()) {
            this.figure.remove();
            return;
        }
        if (this.steps++ % LOOK_STEPS == 0) this.isWatched = this.guards.isWatched(this.post);
        Phase before = this.shift.phase();
        if (before == Phase.ON_DUTY) work();
        Phase now = this.shift.next(situation());
        if (now == Phase.GONE) {
            this.figure.remove();
            return;
        }
        if (now == Phase.SINKING && before != now) {
            release();
            sound(Sound.ENTITY_WARDEN_DIG);
        }
        move();
    }

    private Situation situation() {
        if (!this.isWatched) return Situation.NOBODY;
        return this.target == null ? Situation.QUIET : Situation.MONSTER;
    }

    private void move() {
        double wanted = this.shift.depth();
        if (wanted == this.depth) return;
        this.depth = wanted;
        Location place = this.post.clone().subtract(0, wanted, 0);
        Location look = this.figure.getLocation();
        place.setRotation(look.getYaw(), look.getPitch());
        this.figure.teleportAsync(place);
        if (this.steps % DUST_STEPS == 0) showGround();
    }

    /** Its own voice is off, or it would clatter in the ground. */
    void sound(Sound sound) {
        this.post.getWorld().playSound(this.post, sound, SoundCategory.NEUTRAL, 1f, 1.2f);
    }

    /** Pieces of what it comes through; the block itself stays. */
    private void showGround() {
        Block ground = this.post.getBlock().getRelative(BlockFace.DOWN);
        this.post.getWorld().spawnParticle(Particle.BLOCK, this.post, 20, 0.6, 0.1, 0.6, ground.getBlockData());
    }

    // region Shooting
    private void work() {
        if (this.target != null && !this.guards.isThreat(this.target)) release();
        if (this.target == null && this.steps % LOOK_STEPS == 0) {
            this.target = this.guards.nextFor(this);
            this.untilShot = AIM_STEPS;
        }
        if (this.target != null) shootAt(this.target);
    }

    private void shootAt(Mob monster) {
        Location aim = LaserShot.aim(this.figure.getEyeLocation(), monster);
        this.figure.setRotation(aim.getYaw(), aim.getPitch());
        if (--this.untilShot > 0) return;
        this.untilShot = SHOT_STEPS;
        if (LaserShot.isClear(aim, monster)) {
            this.blocked = 0;
            this.guards.shoot(this.figure, aim);
        } else if (++this.blocked >= MAX_BLOCKED) {
            release();
        }
    }

    private void release() {
        this.target = null;
        this.blocked = 0;
        this.guards.rest(this.duty);
    }
    // endregion
}
