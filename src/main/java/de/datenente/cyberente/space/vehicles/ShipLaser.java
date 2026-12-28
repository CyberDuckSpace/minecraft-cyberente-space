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
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/**
 * The two cannons of the fighter: a left click of the pilot shoots to where they look, but only forwards. The
 * {@link HitRules} say who is hurt, blocks are safe. Where nobody can be hit it only glows.
 */
final class ShipLaser {

    /** Four hearts. */
    static final double DAMAGE = 8;

    static final int COOLDOWN_TICKS = 8;

    static final double REACH = 40;

    /** The muzzles of the cannons, see ship-models.json: x to both sides, y, z. */
    private static final Vector MUZZLE = new Vector(2.5, 0.8, 0.7);

    private static final Particle.DustOptions RED = new Particle.DustOptions(Color.fromRGB(0xFF2A1E), 1.1f);

    private final Ship ship;
    private final GunSight sight;
    private int lastShot = -COOLDOWN_TICKS;

    ShipLaser(Ship ship, GunSight sight) {
        this.ship = ship;
        this.sight = sight;
    }

    VehicleTool tool() {
        return VehicleTool.of(VehicleAction.LASER, this::strike);
    }

    private void strike(Player pilot) {
        if (this.ship.ticks() - this.lastShot < COOLDOWN_TICKS) return;
        this.lastShot = this.ship.ticks();
        GunSight.Aim aim = this.sight.look(pilot, REACH);
        shoot(pilot.getWorld(), aim.end());
        if (aim.target() != null) HitRules.hurt(pilot, aim.target(), DAMAGE);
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
