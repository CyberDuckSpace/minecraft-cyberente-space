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
package de.datenente.cyberente.space.moon;

import com.destroystokyo.paper.entity.ai.Goal;
import com.destroystokyo.paper.entity.ai.GoalKey;
import com.destroystokyo.paper.entity.ai.GoalType;
import com.destroystokyo.paper.entity.ai.MobGoals;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Cow;
import org.bukkit.util.Vector;

/**
 * The moonwalk: a moon cow glides backwards to a place nearby instead of strolling. Fleeing, following wheat and its
 * parents stay as they are. The cow is pushed and turned by hand, as its own walking always goes forward.
 */
final class MoonWalk implements Goal<Cow> {

    /** One of this many moon cows walks backwards, the others walk like any cow. */
    static final int DANCER_CHANCE = 4;

    /** Where the strolls of an animal are among its goals. */
    static final int PRIORITY = 5;

    /** Part of the names of the strolls it replaces. */
    static final String STROLL = "random_stroll";

    /** Blocks per tick: a slow glide. */
    static final double SPEED = 0.07;

    static final double MIN_DISTANCE = 4;
    static final double MAX_DISTANCE = 9;

    /** A standing cow starts in one of this many ticks, like other animals. */
    static final int START_CHANCE = 120;

    static final int MAX_TICKS = 240;

    /** Ticks without getting ahead: first the cow hops, then it gives up. */
    static final int HOP_AFTER_TICKS = 3;

    static final int STUCK_TICKS = 15;
    static final double HOP = 0.42;
    static final double ARRIVED = 0.5;

    /** The cow does not glide down deeper than this. */
    static final int MAX_DROP = 2;

    private final Cow cow;
    private final GoalKey<Cow> key;
    private double targetX;
    private double targetZ;
    private double lastX;
    private double lastZ;
    private int ticks;
    private int stuck;
    private boolean arrived;

    private MoonWalk(Cow cow, GoalKey<Cow> key) {
        this.cow = cow;
        this.key = key;
    }

    /** Chance decides, but by the id: a cow stays what it is after a restart. */
    static boolean isDancer(UUID cow) {
        return Math.floorMod(cow.hashCode(), DANCER_CHANCE) == 0;
    }

    /** For dancers only. Goals are not saved: call it for every cow that appears. On the cow's region. */
    static void teach(Cow cow, GoalKey<Cow> key) {
        if (!isDancer(cow.getUniqueId())) return;
        MobGoals goals = Bukkit.getMobGoals();
        if (goals.hasGoal(cow, key)) return;
        for (Goal<Cow> goal : List.copyOf(goals.getAllGoals(cow))) {
            if (goal.getKey().getNamespacedKey().getKey().contains(STROLL)) goals.removeGoal(cow, goal);
        }
        goals.addGoal(cow, PRIORITY, new MoonWalk(cow, key));
    }

    /** The yaw of a cow that looks against the way it moves. */
    static float yawAgainst(double x, double z) {
        return (float) Math.toDegrees(Math.atan2(x, -z));
    }

    @Override
    public boolean shouldActivate() {
        if (!MoonRules.isMoon(this.cow.getWorld())) return false;
        if (!this.cow.isOnGround() || this.cow.isLeashed() || this.cow.isInsideVehicle()) return false;
        ThreadLocalRandom random = ThreadLocalRandom.current();
        if (random.nextInt(START_CHANCE) != 0) return false;
        double angle = random.nextDouble(2 * Math.PI);
        double distance = random.nextDouble(MIN_DISTANCE, MAX_DISTANCE);
        Location from = this.cow.getLocation();
        this.targetX = from.getX() + Math.cos(angle) * distance;
        this.targetZ = from.getZ() + Math.sin(angle) * distance;
        return true;
    }

    @Override
    public boolean shouldStayActive() {
        return !this.arrived
                && this.ticks < MAX_TICKS
                && this.stuck < STUCK_TICKS
                && MoonRules.isMoon(this.cow.getWorld());
    }

    @Override
    public void start() {
        this.ticks = 0;
        this.stuck = 0;
        this.arrived = false;
        this.cow.getPathfinder().stopPathfinding();
    }

    @Override
    public void stop() {
        // The cow slows down by itself
    }

    @Override
    public void tick() {
        Location at = this.cow.getLocation();
        double x = this.targetX - at.getX();
        double z = this.targetZ - at.getZ();
        double distance = Math.hypot(x, z);
        if (distance < ARRIVED) {
            this.arrived = true;
            return;
        }
        x /= distance;
        z /= distance;
        boolean ahead = Math.hypot(at.getX() - this.lastX, at.getZ() - this.lastZ) >= SPEED / 4;
        this.stuck = this.ticks == 0 || ahead ? 0 : this.stuck + 1;
        this.ticks++;
        this.lastX = at.getX();
        this.lastZ = at.getZ();
        if (!hasGround(at, x, z)) {
            this.stuck = STUCK_TICKS;
            return;
        }
        Vector velocity = this.cow.getVelocity().setX(x * SPEED).setZ(z * SPEED);
        // Probably a step in the way
        if (this.stuck == HOP_AFTER_TICKS && this.cow.isOnGround()) velocity.setY(HOP);
        this.cow.setVelocity(velocity);
        this.cow.setRotation(yawAgainst(x, z), 0);
    }

    /** Whether one block further there is ground to stand on, not too deep. */
    private static boolean hasGround(Location at, double x, double z) {
        World world = at.getWorld();
        int blockX = (int) Math.floor(at.getX() + x);
        int blockZ = (int) Math.floor(at.getZ() + z);
        if (!world.isChunkLoaded(blockX >> 4, blockZ >> 4)) return false;
        if (!Bukkit.isOwnedByCurrentRegion(world, blockX >> 4, blockZ >> 4)) return false;
        for (int drop = 0; drop <= MAX_DROP; drop++) {
            if (world.getBlockAt(blockX, at.getBlockY() - 1 - drop, blockZ).isSolid()) return true;
        }
        return false;
    }

    @Override
    public GoalKey<Cow> getKey() {
        return this.key;
    }

    @Override
    public EnumSet<GoalType> getTypes() {
        return EnumSet.of(GoalType.MOVE, GoalType.LOOK);
    }
}
