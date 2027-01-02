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
package de.datenente.cyberente.space.worlds;

import de.datenente.cyberente.scheduler.TaskHandle;
import de.datenente.cyberente.scheduler.TaskScheduler;
import java.util.function.Consumer;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

/**
 * Brings a player down unhurt from any height: fast at first and caught shortly before the ground. The short effect of
 * slow falling is renewed on the way, so nobody is ever hurt.
 */
public final class SafeFall {

    static final int EFFECT_TICKS = 3 * 20;
    private static final int ANIMAL_TICKS = 15 * 20;
    private static final long RENEW_TICKS = 20;

    /** Higher above the ground than this the fall is fast (blocks). */
    static final double CATCH_GAP = 14;

    /** Blocks per tick. */
    static final double FAST = 1.4;

    static final double CAUGHT = 0.35;

    /** Slower than this nobody falls yet: something still holds or lifts them. */
    static final double FALLING = 0.05;

    private static final long DIVE_TICKS = 4;

    private SafeFall() {}

    /** On the player's thread. */
    public static void start(TaskScheduler scheduler, Player player) {
        slow(player);
        scheduler.runOnTimer(player, task -> renew(task, player), null, RENEW_TICKS, RENEW_TICKS);
    }

    /**
     * Like {@link #start}, but fast until shortly before the ground. On the player's thread.
     *
     * @param onCatch runs when they are caught, again only if the ground goes away below them
     */
    public static void dive(TaskScheduler scheduler, Player player, Consumer<Player> onCatch) {
        slow(player);
        Dive dive = new Dive(player.getLocation(), onCatch);
        scheduler.runOnTimer(player, task -> dive.accept(task, player), null, DIVE_TICKS, DIVE_TICKS);
    }

    /** The downward speed this high above the ground, or 0 to leave the player alone. */
    static double push(double gap, double falling, boolean fast) {
        if (gap > CATCH_GAP) return falling > FALLING ? FAST : 0;
        return fast ? CAUGHT : 0;
    }

    private static final class Dive {
        private final Consumer<Player> onCatch;
        private Location last;
        private boolean fast;

        Dive(Location start, Consumer<Player> onCatch) {
            this.last = start;
            this.onCatch = onCatch;
        }

        void accept(TaskHandle task, Player player) {
            renew(task, player);
            Location place = player.getLocation();
            Location before = this.last;
            this.last = place;
            if (hasLanded(player) || !place.getWorld().equals(before.getWorld())) return;
            // The server does not know the speed of a player
            Vector speed = place.toVector().subtract(before.toVector()).multiply(1.0 / DIVE_TICKS);
            double push = push(gap(place), -speed.getY(), this.fast);
            if (push == 0) return;
            this.fast = push == FAST;
            player.setVelocity(speed.setY(-push));
            if (this.fast) return;
            place.getWorld().spawnParticle(Particle.CLOUD, place, 12, 0.4, 0.1, 0.4, 0.05);
            place.getWorld().playSound(place, Sound.ENTITY_BREEZE_SLIDE, 0.6f, 1.4f);
            this.onCatch.accept(player);
        }

        /** Blocks down to the ground, very many above the void. */
        private static double gap(Location place) {
            World world = place.getWorld();
            double depth = place.getY() - world.getMinHeight();
            if (depth <= 0) return Double.MAX_VALUE;
            RayTraceResult ground = world.rayTraceBlocks(
                    place, new Vector(0, -1, 0), Math.min(depth, CATCH_GAP + 1), FluidCollisionMode.ALWAYS, true);
            return ground == null
                    ? Double.MAX_VALUE
                    : place.getY() - ground.getHitPosition().getY();
        }
    }

    private static void renew(TaskHandle task, Player player) {
        if (!hasLanded(player)) {
            slow(player);
            return;
        }
        task.cancel();
        end(player);
    }

    /** Takes it away, but not the effect of the moon or of a potion. */
    static void end(Player player) {
        PotionEffect left = player.getPotionEffect(PotionEffectType.SLOW_FALLING);
        if (left != null && left.getAmplifier() == 0 && !left.isInfinite() && left.getDuration() <= EFFECT_TICKS) {
            player.removePotionEffect(PotionEffectType.SLOW_FALLING);
        }
    }

    static boolean hasLanded(Player player) {
        return player.isOnGround()
                || player.isInWater()
                || player.isInsideVehicle()
                || player.isFlying()
                || player.isGliding()
                || player.isDead();
    }

    /** A stronger or longer one stays. */
    public static void slow(LivingEntity target) {
        slow(target, EFFECT_TICKS);
    }

    /** Nobody renews it for animals and for players who leave, so it lasts for the whole way down. */
    public static void slowAnimal(LivingEntity target) {
        slow(target, ANIMAL_TICKS);
    }

    private static void slow(LivingEntity target, int ticks) {
        target.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, ticks, 0, true, false));
    }
}
