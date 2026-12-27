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

import de.datenente.cyberente.space.lobby.LobbyGenerator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Bukkit;
import org.bukkit.FluidCollisionMode;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Boss;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.metadata.MetadataValue;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

/**
 * What comes out below a {@link Ufo} when its pilot swings their arm: a small flash that is only an effect. Swinging on
 * and on makes a tractor beam of it, which lifts whoever is right below the UFO a bit. On the region of the UFO.
 */
final class UfoBeam {

    /** This many swings in a row switch the beam on. */
    static final int SWINGS_FOR_BEAM = 3;

    /** Longer without a swing than this and the row is over (ticks): clicks into the air do not repeat by themselves. */
    static final int MAX_SWING_GAP = 12;

    /** The beam reaches this far down and this far to the sides (blocks). */
    static final double REACH = 14;

    static final double RADIUS = 2.5;

    /** Nobody is lifted further than this from where the beam caught them, or closer to the UFO than the gap. */
    static final double MAX_LIFT = 6;

    static final double UFO_GAP = 2.5;

    static final double LIFT_SPEED = 0.15;

    /** Part of the way that is left, lifted per tick: the end is smooth. */
    static final double LIFT_RATIO = 0.2;

    /** Afterwards everybody sinks slowly for this long, also over a cliff. */
    static final int SAFE_FALL_TICKS = 20 * 20;

    private static final int SAFE_FALL_INTERVAL_TICKS = 20;
    private static final int MAX_TARGETS = 8;

    /** Plugins that hide players mark them with this. */
    private static final String VANISHED = "vanished";

    private int swings;
    private int lastSwing;

    /** Where the beam caught somebody (height). */
    private final Map<UUID, Double> caught = new HashMap<>();

    // region Swinging
    /** @return whether this swing makes a flash; with the beam on it only keeps the beam */
    boolean swing(int tick) {
        if (this.swings > 0 && tick - this.lastSwing > MAX_SWING_GAP) this.swings = 0;
        this.lastSwing = tick;
        this.swings++;
        return this.swings < SWINGS_FOR_BEAM;
    }

    boolean isPulling(int tick) {
        return this.swings >= SWINGS_FOR_BEAM && tick - this.lastSwing <= MAX_SWING_GAP;
    }

    void stop() {
        this.swings = 0;
        this.caught.clear();
    }

    /** The speed upwards of somebody in the beam. */
    static double lift(double height, double caughtAt, double ufo) {
        double way = Math.min(caughtAt + MAX_LIFT, ufo - UFO_GAP) - height;
        return Math.clamp(way * LIFT_RATIO, 0, LIFT_SPEED);
    }
    // endregion

    // region Effects
    /** A zigzag of sparks down to the ground; no real lightning, nothing burns and nobody is hurt. */
    static void flash(Location ufo, double gap) {
        World world = ufo.getWorld();
        ThreadLocalRandom random = ThreadLocalRandom.current();
        Location from = ufo.clone();
        double length = Math.min(gap, REACH);
        for (double down = 0; down < length; down += 1.5) {
            Location to = ufo.clone().subtract(0, Math.min(down + 1.5, length), 0);
            to.add(random.nextDouble(-0.7, 0.7), 0, random.nextDouble(-0.7, 0.7));
            Vector step = to.toVector().subtract(from.toVector()).multiply(0.2);
            for (int part = 0; part < 5; part++) {
                world.spawnParticle(Particle.ELECTRIC_SPARK, from.add(step), 2, 0.02, 0.02, 0.02, 0);
            }
        }
        world.spawnParticle(Particle.ELECTRIC_SPARK, from, 12, 0.3, 0.1, 0.3, 0.2);
        world.playSound(ufo, Sound.ENTITY_LIGHTNING_BOLT_IMPACT, 0.4f, 1.8f);
    }

    private static void glow(Location ufo, double gap, int tick) {
        World world = ufo.getWorld();
        double length = Math.min(gap, REACH);
        for (double down = 0.5; down < length; down += 1) {
            double angle = tick * 0.35 + down;
            double radius = 0.6 + (RADIUS - 0.6) * down / REACH;
            Location spot = ufo.clone().add(Math.cos(angle) * radius, -down, Math.sin(angle) * radius);
            world.spawnParticle(Particle.END_ROD, spot, 1, 0, 0, 0, 0);
        }
        if (tick % 10 == 0) world.playSound(ufo, Sound.BLOCK_BEACON_AMBIENT, 1f, 2f);
    }
    // endregion

    // region Pulling
    /** One tick; without swings it does nothing. */
    void tick(Player pilot, Location ufo, double gap, int tick) {
        if (!isPulling(tick)) {
            this.caught.clear();
            return;
        }
        glow(ufo, gap, tick);
        // The lobby is a place where nobody is bothered
        if (LobbyGenerator.isLobby(ufo.getWorld())) return;
        Set<UUID> present = new HashSet<>();
        BoundingBox below = new BoundingBox(
                ufo.getX() - RADIUS,
                ufo.getY() - REACH,
                ufo.getZ() - RADIUS,
                ufo.getX() + RADIUS,
                ufo.getY(),
                ufo.getZ() + RADIUS);
        for (Entity entity : ufo.getWorld().getNearbyEntities(below)) {
            if (present.size() >= MAX_TARGETS) break;
            if (!(entity instanceof LivingEntity target) || !isTarget(pilot, target, ufo)) continue;
            present.add(target.getUniqueId());
            pull(target, ufo, tick);
        }
        this.caught.keySet().retainAll(present);
    }

    private void pull(LivingEntity target, Location ufo, int tick) {
        double height = target.getLocation().getY();
        Double before = this.caught.putIfAbsent(target.getUniqueId(), height);
        if (before == null || tick % SAFE_FALL_INTERVAL_TICKS == 0) {
            target.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, SAFE_FALL_TICKS, 0, true, false));
        }
        target.setFallDistance(0f);
        double lift = lift(height, before == null ? height : before, ufo.getY());
        target.setVelocity(target.getVelocity().multiply(0.5).setY(lift));
    }

    static boolean isTarget(Player pilot, LivingEntity target, Location ufo) {
        // Folia: only what this thread may touch
        if (!Bukkit.isOwnedByCurrentRegion(target) || target.isDead()) return false;
        // Riders, seats of vehicles, the mission leader and other NPCs
        if (target.isInsideVehicle() || !target.getPassengers().isEmpty() || target.isInvulnerable()) return false;
        if (target instanceof ArmorStand || target instanceof Boss) return false;
        if (target instanceof Player player && !isPlaying(pilot, player)) return false;
        Location place = target.getLocation();
        double dx = place.getX() - ufo.getX();
        double dz = place.getZ() - ufo.getZ();
        return dx * dx + dz * dz <= RADIUS * RADIUS && isOpen(target.getEyeLocation(), ufo);
    }

    private static boolean isPlaying(Player pilot, Player player) {
        return player.getGameMode() != GameMode.SPECTATOR
                && !player.isFlying()
                && pilot.canSee(player)
                && player.getMetadata(VANISHED).stream().noneMatch(MetadataValue::asBoolean);
    }

    /** Not through a roof. */
    private static boolean isOpen(Location head, Location ufo) {
        double way = ufo.getY() - head.getY();
        if (way <= 0) return true;
        RayTraceResult roof =
                head.getWorld().rayTraceBlocks(head, new Vector(0, 1, 0), way, FluidCollisionMode.NEVER, true);
        return roof == null;
    }
    // endregion
}
