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
package de.datenente.cyberente.space.defense;

import de.datenente.cyberente.space.combat.HitRules;
import de.datenente.cyberente.space.guns.GunStyle;
import de.datenente.cyberente.space.guns.LaserShot;
import de.datenente.cyberente.space.moon.laser.LaserBolts;
import de.datenente.cyberente.space.upgrades.GunPower;
import java.util.Comparator;
import java.util.Optional;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.LivingEntity;

/** Shoots at creatures with the same {@link LaserShot} as the laser guns. */
abstract class CreatureTargets<T extends LivingEntity> implements TargetKind {

    /** As much as a laser gun. */
    private static final double DAMAGE = 6;

    private final Class<T> type;
    private final HitRules rules;
    private final LaserBolts bolts;

    CreatureTargets(Class<T> type, HitRules rules, LaserBolts bolts) {
        this.type = type;
        this.rules = rules;
        this.bolts = bolts;
    }

    HitRules rules() {
        return this.rules;
    }

    /** Whether this laser shoots at somebody in its range. On the region of both. */
    abstract boolean isTarget(LaserPost laser, T creature);

    @Override
    public Optional<Target> find(LaserPost laser) {
        return laser.around(this.type).stream()
                .filter(creature -> isTarget(laser, creature))
                .sorted(Comparator.comparingDouble(
                        creature -> creature.getLocation().distanceSquared(laser.muzzle())))
                .filter(creature -> LaserShot.isClear(laser.muzzle(), creature, laser.range()))
                .findFirst()
                .map(creature -> new Sighted(laser, creature));
    }

    private final class Sighted implements Target {

        private final LaserPost laser;
        private final T creature;

        Sighted(LaserPost laser, T creature) {
            this.laser = laser;
            this.creature = creature;
        }

        @Override
        public Location place() {
            return this.creature.getLocation().add(0, this.creature.getHeight() / 2, 0);
        }

        @Override
        public void shoot() {
            if (!Bukkit.isOwnedByCurrentRegion(this.creature) || !this.creature.isValid()) return;
            Location aim = LaserShot.aim(this.laser.muzzle(), this.creature);
            LaserShot shot = new LaserShot(
                    rules(),
                    (body, entity) -> CreatureTargets.this.type.isInstance(entity)
                            && this.laser.reaches(entity.getLocation())
                            && isTarget(this.laser, CreatureTargets.this.type.cast(entity)),
                    CreatureTargets.this.bolts,
                    GunStyle.LASER_GUN);
            shot.fire(this.laser.body(), aim, new GunPower(DAMAGE, this.laser.range(), Turret.PAUSE_TICKS));
        }
    }
}
