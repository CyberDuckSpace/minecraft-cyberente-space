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
package de.datenente.cyberente.space.combat;

import de.datenente.cyberente.scheduler.TaskHandle;
import de.datenente.cyberente.space.sounds.SoundGroup;
import java.util.Set;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import org.bukkit.Bukkit;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;
import org.jspecify.annotations.Nullable;

/**
 * A rocket on its way: straight on until it meets a block or somebody the {@link HitRules} allow to be hit. There it
 * bursts and hurts everybody close to it, but not through walls. Blocks stay whole.
 *
 * <p>Runs on the scheduler of its {@link RocketBody}. It is gone without a hit after {@link #RANGE}, at the border of
 * the loaded chunks (Folia: of its region) and if its shooter is not there any more: nobody else could be blamed.
 */
final class Rocket implements Consumer<TaskHandle>, FlyingRocket {
    static final double RANGE = 120;
    /** Blocks per tick; a fighter flies less than half as fast. */
    static final double SPEED = 2.5;

    /** Eight hearts for who it meets. */
    static final double DAMAGE = 16;
    /** Who stands beside it gets less, down to this at the edge of the blast. */
    static final double EDGE_DAMAGE = 4;

    static final double BLAST_RADIUS = 3.5;

    /** How far beside its middle it still meets somebody. */
    private static final double SIZE = 0.4;
    /** A blast on a wall begins in front of it. */
    private static final double OFF_THE_WALL = 0.1;

    private final HitRules hits;
    private final BooleanSupplier enabled;
    private final RocketBody body;
    private final UUID shooter;
    private final Set<UUID> crew;
    private final Vector direction;
    private final Location start;

    /** Lasers look at it from other regions. */
    private volatile Location place;

    private volatile boolean isStopped;
    private boolean isOver;
    private double left = RANGE;

    /**
     * @param place where it starts, looking where it flies
     * @param crew who sits with the shooter and is safe
     */
    Rocket(HitRules hits, BooleanSupplier enabled, RocketBody body, Location place, UUID shooter, Set<UUID> crew) {
        this.hits = hits;
        this.enabled = enabled;
        this.body = body;
        this.place = place;
        this.start = place.clone();
        this.shooter = shooter;
        this.crew = crew;
        this.direction = place.getDirection();
    }

    /** Whether a rocket can be here. The chunks around belong to it: the blast reaches into them. */
    static boolean canBeAt(Location place) {
        return place.isChunkLoaded() && Bukkit.isOwnedByCurrentRegion(place, 1);
    }

    @Override
    public void accept(TaskHandle handle) {
        if (this.isStopped) puff();
        Player player = this.isStopped ? null : pilot();
        if (player == null || !this.enabled.getAsBoolean() || !fly(player)) {
            handle.cancel();
            this.isOver = true;
            this.body.remove();
        }
    }

    /** On its own thread. */
    boolean isOver() {
        return this.isOver;
    }

    // region For those who stop it
    private void puff() {
        World world = this.place.getWorld();
        world.spawnParticle(Particle.EXPLOSION, this.place, 2, 0.3, 0.3, 0.3, 0, null, true);
        SoundGroup.WEAPONS.around(this.place, Sound.ENTITY_GENERIC_EXPLODE, SoundCategory.PLAYERS, 1.5f, 1.6f);
    }

    @Override
    public Location place() {
        return this.place.clone();
    }

    @Override
    public UUID shooter() {
        return this.shooter;
    }

    @Override
    public boolean isInSight(Location from) {
        Location here = this.place;
        return Bukkit.isOwnedByCurrentRegion(here) && isFree(from, here.toVector());
    }

    @Override
    public boolean stop() {
        boolean isFirst = !this.isStopped;
        this.isStopped = true;
        return isFirst;
    }
    // endregion

    private @Nullable Player pilot() {
        Player player = Bukkit.getPlayer(this.shooter);
        boolean here = player != null
                && player.getWorld().equals(this.place.getWorld())
                && Bukkit.isOwnedByCurrentRegion(player)
                && !player.isDead();
        return here ? player : null;
    }

    /** @return whether it flies on */
    private boolean fly(Player player) {
        double step = Math.min(SPEED, this.left);
        Location next = this.place.clone().add(this.direction.clone().multiply(step));
        if (step <= 0 || !canBeAt(next)) return false;
        World world = this.place.getWorld();
        RayTraceResult hit = world.rayTrace(
                this.place,
                this.direction,
                step,
                FluidCollisionMode.NEVER,
                true,
                SIZE,
                target -> isTarget(player, target));
        if (hit != null) {
            burst(player, hit);
            return false;
        }
        world.spawnParticle(Particle.FLAME, this.place, 2, 0.03, 0.03, 0.03, 0.01, null, true);
        world.spawnParticle(Particle.SMOKE, this.place, 4, 0.08, 0.08, 0.08, 0.01, null, true);
        this.left -= step;
        this.place = next;
        this.body.moveTo(next);
        return true;
    }

    private boolean isTarget(Player player, Entity target) {
        return !this.crew.contains(target.getUniqueId()) && this.hits.canHit(player, this.start, target);
    }

    private void burst(Player player, RayTraceResult hit) {
        World world = this.place.getWorld();
        Vector middle = hit.getHitPosition().subtract(this.direction.clone().multiply(OFF_THE_WALL));
        Location center = middle.toLocation(world);
        world.spawnParticle(Particle.EXPLOSION, center, 4, 0.6, 0.6, 0.6, 0, null, true);
        SoundGroup.WEAPONS.around(center, Sound.ENTITY_GENERIC_EXPLODE, SoundCategory.PLAYERS, 2f, 1.2f);
        Entity met = hit.getHitEntity();
        for (Entity near : world.getNearbyEntities(
                center, BLAST_RADIUS, BLAST_RADIUS, BLAST_RADIUS, target -> isTarget(player, target))) {
            LivingEntity target = (LivingEntity) near;
            double damage = target.equals(met) ? DAMAGE : damageAt(distance(middle, target));
            if (damage > 0 && (target.equals(met) || isInSight(center, target))) {
                HitRules.hurt(player, target, damage);
            }
        }
    }

    /** From a point to the nearest place of somebody. */
    private static double distance(Vector from, Entity target) {
        Vector low = target.getBoundingBox().getMin();
        Vector high = target.getBoundingBox().getMax();
        return from.distance(Vector.getMaximum(low, Vector.getMinimum(high, from)));
    }

    static double damageAt(double distance) {
        if (distance > BLAST_RADIUS) return 0;
        return DAMAGE - (DAMAGE - EDGE_DAMAGE) * distance / BLAST_RADIUS;
    }

    private static boolean isInSight(Location center, LivingEntity target) {
        return isFree(center, target.getBoundingBox().getCenter())
                || isFree(center, target.getEyeLocation().toVector());
    }

    /** Whether no block is between two places. */
    static boolean isFree(Location from, Vector to) {
        Vector way = to.clone().subtract(from.toVector());
        double length = way.length();
        return length < 0.01
                || from.getWorld().rayTraceBlocks(from, way, length, FluidCollisionMode.NEVER, true) == null;
    }
}
