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
 * The two cannons of a ship: a left click of the pilot shoots to where they look, but only forwards. The
 * {@link HitRules} say who is hurt, blocks are safe. Where nobody can be hit it only glows.
 */
final class ShipLaser {

    /**
     * How strong it is.
     *
     * @param damage two are one heart
     * @param pause between two shots (ticks)
     * @param reach in blocks
     * @param muzzle of the cannons, see ship-models.json: x to both sides, y, z
     */
    record Strength(double damage, int pause, double reach, Vector muzzle) {}

    static final Strength FIGHTER = new Strength(8, 8, 80, new Vector(2.5, 0.8, 0.7));

    /** Ships that are no warships can only defend themselves. */
    static final Strength RESCUE = new Strength(3, 12, 50, new Vector(0.9, 0.7, 2.8));

    static final Strength FREIGHTER = new Strength(3, 12, 50, new Vector(1.1, 0.6, 3.2));

    /** Particles for each block of the way. */
    private static final double DENSITY = 1.2;

    private static final Particle.DustOptions RED = new Particle.DustOptions(Color.fromRGB(0xFF2A1E), 1.1f);

    private final Ship ship;
    private final GunSight sight;
    private final Strength strength;
    private int lastShot;

    ShipLaser(Ship ship, GunSight sight, Strength strength) {
        this.ship = ship;
        this.sight = sight;
        this.strength = strength;
        this.lastShot = -strength.pause();
    }

    VehicleTool tool() {
        return VehicleTool.of(VehicleAction.LASER, this::strike);
    }

    private void strike(Player pilot) {
        if (this.ship.ticks() - this.lastShot < this.strength.pause()) return;
        this.lastShot = this.ship.ticks();
        GunSight.Aim aim = this.sight.look(pilot, this.strength.reach());
        shoot(pilot.getWorld(), aim.end());
        if (aim.target() != null) HitRules.hurt(pilot, aim.target(), this.strength.damage());
    }

    private void shoot(World world, Vector end) {
        Location place = this.ship.place();
        Vector muzzle = this.strength.muzzle();
        for (int side = -1; side <= 1; side += 2) {
            Vector from = place.toVector()
                    .add(CarBody.offset(place.getYaw(), (float) (side * muzzle.getX()), (float) muzzle.getZ()))
                    .add(new Vector(0, muzzle.getY(), 0));
            Vector way = end.clone().subtract(from);
            int points = Math.max(1, (int) (way.length() * DENSITY));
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
