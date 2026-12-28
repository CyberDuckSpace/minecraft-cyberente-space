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
import de.datenente.cyberente.space.worlds.SafeFall;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Consumer;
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
import org.bukkit.util.BoundingBox;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;
import org.jspecify.annotations.Nullable;

/**
 * What comes out below a {@link Ship}: a left click of the pilot is a flash that hurts whoever is right below, a right
 * click switches the tractor beam. It pulls players into a free seat, or holds everybody below the UFO, so cows can be carried.
 * On the region of the UFO.
 */
final class UfoBeam {

    enum Mode {
        OFF,
        /** Players are pulled all the way into the UFO, animals only a bit. */
        BOARD,
        /** Everybody hangs below the UFO and comes along. */
        HOLD;

        Mode next() {
            return values()[(ordinal() + 1) % values().length];
        }
    }

    /** Three hearts. */
    static final double FLASH_DAMAGE = 6;

    /** Ticks between two flashes. */
    static final int FLASH_PAUSE = 10;

    /** A held right button clicks again and again; only a click after a pause of this many ticks counts. */
    static final int PRESS_PAUSE = 8;

    /** The beam reaches this far down and this far to the sides (blocks). */
    static final double REACH = 14;

    static final double RADIUS = 2.5;

    /** Whom the beam holds may lag behind this far while the UFO flies. */
    static final double HOLD_RADIUS = 5;

    /** Whom the beam holds hangs this far below the UFO. */
    static final double HOLD_GAP = 5;

    private static final double HOLD_RATIO = 0.35;
    private static final double MAX_HOLD_SPEED = 1.2;

    /** Without a seat for them nobody is lifted further than this from where the beam caught them, or closer to the UFO than the gap. */
    static final double MAX_LIFT = 6;

    static final double UFO_GAP = 2.5;

    /** Players this close to the UFO get in. */
    static final double BOARD_GAP = UFO_GAP + 0.5;

    static final double LIFT_SPEED = 0.15;

    /** Part of the way that is left, lifted per tick: the end is smooth. */
    static final double LIFT_RATIO = 0.2;

    private static final int SAFE_FALL_INTERVAL_TICKS = 20;
    private static final int MAX_TARGETS = 8;

    /** Plugins that hide players mark them with this. */
    private static final String VANISHED = "vanished";

    /** Afterwards players sink slowly to the ground, also over a cliff. */
    private final Consumer<Player> fallSafely;

    private Mode mode = Mode.OFF;
    private int lastFlash = -FLASH_PAUSE;
    private int lastPress = -PRESS_PAUSE;

    /** Where the beam caught somebody (height). */
    private final Map<UUID, Double> caught = new HashMap<>();

    UfoBeam(Consumer<Player> fallSafely) {
        this.fallSafely = fallSafely;
    }

    // region Clicks
    /** @return whether this left click makes a flash */
    boolean strike(int tick) {
        if (tick - this.lastFlash < FLASH_PAUSE) return false;
        this.lastFlash = tick;
        return true;
    }

    /** @return whether this right click has switched the beam */
    boolean press(int tick) {
        boolean held = tick - this.lastPress < PRESS_PAUSE;
        this.lastPress = tick;
        if (held) return false;
        this.mode = this.mode.next();
        this.caught.clear();
        return true;
    }

    Mode mode() {
        return this.mode;
    }

    void stop() {
        this.mode = Mode.OFF;
        this.caught.clear();
    }

    /** The speed to somewhere below the UFO, for whom the beam holds. */
    static Vector hold(Vector way) {
        Vector speed = way.clone().multiply(HOLD_RATIO);
        return speed.length() > MAX_HOLD_SPEED ? speed.normalize().multiply(MAX_HOLD_SPEED) : speed;
    }

    /**
     * The speed upwards of somebody in the beam.
     *
     * @param highest the height where the way ends, never closer to the UFO than the gap
     */
    static double lift(double height, double highest, double ufo) {
        double way = Math.min(highest, ufo - UFO_GAP) - height;
        return Math.clamp(way * LIFT_RATIO, 0, LIFT_SPEED);
    }
    // endregion

    // region Effects
    /** A zigzag of sparks down to the ground; no real lightning, nothing burns. */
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

    /** Hurts whoever is right below, but nobody in the lobby. */
    static void hurt(Player pilot, Location ufo) {
        if (LobbyGenerator.isLobby(ufo.getWorld())) return;
        for (Entity entity : ufo.getWorld().getNearbyEntities(below(ufo, RADIUS))) {
            if (entity instanceof LivingEntity target && isTarget(pilot, target, ufo, RADIUS)) {
                target.damage(FLASH_DAMAGE, pilot);
            }
        }
    }

    private static BoundingBox below(Location ufo, double radius) {
        return new BoundingBox(
                ufo.getX() - radius,
                ufo.getY() - REACH,
                ufo.getZ() - radius,
                ufo.getX() + radius,
                ufo.getY(),
                ufo.getZ() + radius);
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
    /**
     * One tick; switched off it does nothing.
     *
     * @param aboard takes a player who has reached the UFO; null without a free seat
     */
    void tick(Player pilot, Location ufo, double gap, int tick, @Nullable Consumer<Player> aboard) {
        if (this.mode == Mode.OFF) return;
        glow(ufo, gap, tick);
        // The lobby is a place where nobody is bothered
        if (LobbyGenerator.isLobby(ufo.getWorld())) return;
        Set<UUID> present = new HashSet<>();
        for (Entity entity : ufo.getWorld().getNearbyEntities(below(ufo, HOLD_RADIUS))) {
            if (present.size() >= MAX_TARGETS) break;
            boolean held = this.mode == Mode.HOLD;
            double radius = held && this.caught.containsKey(entity.getUniqueId()) ? HOLD_RADIUS : RADIUS;
            if (!(entity instanceof LivingEntity target) || !isTarget(pilot, target, ufo, radius)) continue;
            present.add(target.getUniqueId());
            double caughtAt = grab(target, tick);
            boolean boards = !held && aboard != null && target instanceof Player;
            if (held) holdBelow(ufo, target);
            else liftTo(boards ? ufo.getY() : caughtAt + MAX_LIFT, target, ufo);
            if (boards && target.getLocation().getY() >= ufo.getY() - BOARD_GAP) {
                aboard.accept((Player) target);
                // The seat may have been the last one
                break;
            }
        }
        this.caught.keySet().retainAll(present);
    }

    /**
     * Whoever is in the beam does not fall any more.
     *
     * @return how high they were when the beam caught them
     */
    private double grab(LivingEntity target, int tick) {
        double height = target.getLocation().getY();
        Double before = this.caught.putIfAbsent(target.getUniqueId(), height);
        if (before == null || tick % SAFE_FALL_INTERVAL_TICKS == 0) {
            if (target instanceof Player) SafeFall.slow(target);
            else SafeFall.slowAnimal(target);
        }
        if (before == null && target instanceof Player player) this.fallSafely.accept(player);
        target.setFallDistance(0f);
        return before == null ? height : before;
    }

    private static void holdBelow(Location ufo, LivingEntity target) {
        Location place = target.getLocation();
        target.setVelocity(hold(ufo.toVector().subtract(place.toVector()).subtract(new Vector(0, HOLD_GAP, 0))));
    }

    private static void liftTo(double highest, LivingEntity target, Location ufo) {
        double lift = lift(target.getLocation().getY(), highest, ufo.getY());
        target.setVelocity(target.getVelocity().multiply(0.5).setY(lift));
    }

    static boolean isTarget(Player pilot, LivingEntity target, Location ufo, double radius) {
        // Folia: only what this thread may touch
        if (!Bukkit.isOwnedByCurrentRegion(target) || target.isDead()) return false;
        // Riders, seats of vehicles, the mission leader and other NPCs
        if (target.isInsideVehicle() || !target.getPassengers().isEmpty() || target.isInvulnerable()) return false;
        if (target instanceof ArmorStand || target instanceof Boss) return false;
        if (target instanceof Player player && !isPlaying(pilot, player)) return false;
        Location place = target.getLocation();
        double dx = place.getX() - ufo.getX();
        double dz = place.getZ() - ufo.getZ();
        return dx * dx + dz * dz <= radius * radius && isOpen(target.getEyeLocation(), ufo);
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
