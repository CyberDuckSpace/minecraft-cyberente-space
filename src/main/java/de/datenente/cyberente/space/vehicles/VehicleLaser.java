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
 * The cannons of an {@link ArmedVehicle}: a left click of the driver shoots to where they point ({@link ArmedVehicle#aim}). The
 * {@link HitRules} say who is hurt, blocks are safe. In protected zones it does not shoot, like the rockets.
 */
final class VehicleLaser {

    /**
     * How strong it is.
     *
     * @param damage two are one heart
     * @param pause between two shots (ticks)
     * @param reach in blocks
     * @param muzzle of the cannons, see ship-models.json: x to both sides, y, z; at x = 0 there is only one
     */
    record Strength(double damage, int pause, double reach, Vector muzzle) {
        /** The turret of an armoured car: slower than the fighter, and not as far. */
        static Strength ofTurret(double damage, Vector muzzle) {
            return new Strength(damage, 14, 60, muzzle);
        }
    }

    static final Strength FIGHTER = new Strength(8, 8, 80, new Vector(2.5, 0.8, 0.7));

    /** As strong as the fighter, the cannons are at the tips of the wings. */
    static final Strength COMBAT_PLANE = new Strength(8, 8, 80, new Vector(2.95, 0.8, 0));

    /** Ships that are no warships can only defend themselves. */
    static final Strength RESCUE = new Strength(3, 12, 50, new Vector(0.9, 0.7, 2.8));

    static final Strength FREIGHTER = new Strength(3, 12, 50, new Vector(1.1, 0.6, 3.2));

    /** Particles for each block of the way. */
    private static final double DENSITY = 1.2;

    private static final Particle.DustOptions RED = new Particle.DustOptions(Color.fromRGB(0xFF2A1E), 1.1f);

    private final ArmedVehicle vehicle;
    private final GunSight sight;
    private final Strength strength;
    private final ShotRefusal refusal;
    private int ready;

    VehicleLaser(ArmedVehicle vehicle, GunSight sight, Strength strength) {
        this.vehicle = vehicle;
        this.sight = sight;
        this.strength = strength;
        this.refusal = new ShotRefusal(vehicle);
    }

    VehicleTool tool() {
        return VehicleTool.of(VehicleAction.LASER, this::strike);
    }

    private void strike(Player pilot) {
        int tick = this.vehicle.ticks();
        if (tick < this.ready) return;
        if (this.vehicle.guns().hits().isProtected(pilot.getEyeLocation())) {
            this.ready = tick + ShotRefusal.PAUSE;
            this.refusal.show(pilot, "vehicle.laser.protected");
            return;
        }
        this.ready = tick + this.strength.pause();
        GunSight.Aim aim = this.sight.look(pilot, this.strength.reach());
        shoot(pilot.getWorld(), aim.end());
        if (aim.target() != null) this.vehicle.guns().hits().hurtByLaser(pilot, aim.target(), this.strength.damage());
    }

    private void shoot(World world, Vector end) {
        Location place = this.vehicle.place();
        Vector muzzle = this.strength.muzzle();
        boolean isSingle = muzzle.getX() == 0;
        for (int side = isSingle ? 1 : -1; side <= 1; side += 2) {
            Vector from = this.vehicle
                    .mount(muzzle.clone().setX(side * muzzle.getX()))
                    .toVector();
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
        world.playSound(place, Sound.ENTITY_BLAZE_SHOOT, 0.8f, 1.9f);
    }
}
