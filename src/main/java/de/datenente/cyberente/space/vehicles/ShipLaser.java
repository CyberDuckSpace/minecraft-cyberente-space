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

import de.datenente.cyberente.space.combat.HitRules;
import java.util.Optional;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

/**
 * The two cannons of the fighter: a left click of the pilot shoots to where they look, but only forwards. The
 * {@link HitRules} say who is hurt, blocks are safe. Where nobody can be hit it only glows.
 */
final class ShipLaser implements ShipAbility {

    /** Four hearts. */
    static final double DAMAGE = 8;

    static final int COOLDOWN_TICKS = 8;

    static final double REACH = 40;

    /** The pilot can aim this far away from the front of the ship (degrees). */
    static final double MAX_ANGLE = 60;

    /** Targets are hit this far beside the middle of the ray, the pilot sits in a moving ship. */
    private static final double RAY_SIZE = 0.7;

    /** The muzzles of the cannons, see ship-models.json: x to both sides, y, z. */
    private static final Vector MUZZLE = new Vector(2.5, 0.8, 0.7);

    /** The ray is looked for in steps of this length: Folia only lets us look into our own region. */
    private static final int STEP = 4;

    private static final Particle.DustOptions RED = new Particle.DustOptions(Color.fromRGB(0xFF2A1E), 1.1f);

    private final Ship ship;
    private int lastShot = -COOLDOWN_TICKS;

    ShipLaser(Ship ship) {
        this.ship = ship;
    }

    @Override
    public Optional<ShipTool> weapon() {
        return Optional.of(ShipTool.of(ShipAction.LASER, () -> 0, this::strike));
    }

    private void strike(Player pilot) {
        if (this.ship.ticks() - this.lastShot < COOLDOWN_TICKS) return;
        this.lastShot = this.ship.ticks();
        Location eye = pilot.getEyeLocation();
        Vector direction = aim(eye.getDirection(), this.ship.forward());
        double reach = reach(eye, direction);
        RayTraceResult hit = reach < 1
                ? null
                : eye.getWorld()
                        .rayTrace(
                                eye,
                                direction,
                                reach,
                                FluidCollisionMode.NEVER,
                                true,
                                RAY_SIZE,
                                target -> isTarget(pilot, target));
        Vector end = hit == null ? eye.toVector().add(direction.multiply(reach)) : hit.getHitPosition();
        shoot(eye.getWorld(), end);
        if (hit != null && hit.getHitEntity() instanceof LivingEntity target) HitRules.hurt(pilot, target, DAMAGE);
    }

    /** Where the pilot looks, or straight on if that is not in front of the ship. */
    static Vector aim(Vector view, Vector forward) {
        return Math.toDegrees(view.angle(forward)) <= MAX_ANGLE ? view.clone() : forward.clone();
    }

    /** Nobody shoots at who sits in the same ship. */
    private boolean isTarget(Player pilot, Entity entity) {
        return this.ship.services().hits().canHit(pilot, entity)
                && !this.ship.riders().contains(entity);
    }

    private static double reach(Location eye, Vector direction) {
        double reach = 0;
        while (reach < REACH) {
            Location next = eye.clone().add(direction.clone().multiply(reach + STEP));
            if (!next.isChunkLoaded() || !Bukkit.isOwnedByCurrentRegion(next)) break;
            reach += STEP;
        }
        return reach;
    }

    private void shoot(World world, Vector end) {
        Location place = this.ship.place();
        for (int side = -1; side <= 1; side += 2) {
            Vector from = place.toVector()
                    .add(CarBody.offset(place.getYaw(), (float) (side * MUZZLE.getX()), (float) MUZZLE.getZ()))
                    .add(new Vector(0, MUZZLE.getY(), 0));
            Vector way = end.clone().subtract(from);
            int points = Math.max(1, (int) (way.length() * 2));
            for (int point = 0; point <= points; point++) {
                Location spot = from.clone()
                        .add(way.clone().multiply((double) point / points))
                        .toLocation(world);
                world.spawnParticle(Particle.DUST, spot, 1, 0, 0, 0, 0, RED, true);
            }
        }
        world.spawnParticle(Particle.CRIT, end.toLocation(world), 8, 0.2, 0.2, 0.2, 0.2);
        this.ship.sound(Sound.ENTITY_BLAZE_SHOOT, 0.8f, 1.9f);
    }
}
