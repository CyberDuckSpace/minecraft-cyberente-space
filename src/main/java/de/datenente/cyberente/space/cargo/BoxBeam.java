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
package de.datenente.cyberente.space.cargo;

import de.datenente.cyberente.space.freight.CargoBox;
import de.datenente.cyberente.space.gravity.HeavyObject;
import de.datenente.cyberente.space.vehicles.ship.Ship;
import de.datenente.cyberente.space.vehicles.ship.animals.BeamPower;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Player;
import org.bukkit.util.BoundingBox;

/** The tractor beam of a ship for cargo boxes: it pulls them up and in, or lets them hang. On the region of the ship. */
final class BoxBeam {

    /** This far to the sides it takes boxes, and this far they may lag behind (blocks). */
    private static final double RADIUS = 3.5;

    private static final double HOLD_RADIUS = 6;

    /** Between the ship and the top of a box that has arrived (blocks). */
    private static final double SPACE = 0.7;

    /** From here on it goes in (blocks). */
    private static final double ARRIVED = 0.8;

    /** Faster than the lift, to stay below a ship that flies. */
    private static final double FOLLOW_SPEED = 1.2;

    /** What happens at the top. */
    interface Hatch {
        void take(Ship ship, CargoBox box, Player pilot);
    }

    private final BoxYard yard;
    private final BoxAccess access;
    private final Hatch hatch;

    BoxBeam(BoxYard yard, BoxAccess access, Hatch hatch) {
        this.yard = yard;
        this.access = access;
        this.hatch = hatch;
    }

    /** @return how many hang in it */
    int tick(Player pilot, CargoDeck deck, boolean pulls) {
        Ship ship = deck.ship();
        Location top = ship.place();
        BeamPower power = ship.beam();
        double depth = power.reach() + HOLD_RADIUS;
        BoundingBox below = BoundingBox.of(top, HOLD_RADIUS, 0, HOLD_RADIUS).expand(0, depth, 0, 0, 0, 0);
        Map<UUID, Double> caught = deck.caught;
        Set<UUID> present = new HashSet<>();
        for (Entity entity : top.getWorld().getNearbyEntities(below, BoxBeam::isAnchor)) {
            CargoBox box = this.yard.of(entity).orElse(null);
            HeavyObject object = box == null ? null : this.yard.object(box.id());
            if (object == null || object.isHeld() || !this.access.mayMove(pilot.getUniqueId(), box)) continue;
            double gap = top.getY() - object.location().getY();
            boolean isCaught = caught.containsKey(box.id());
            if (!isCaught && !(pulls && catches(top, object, gap, power) && caught.size() < power.targets())) continue;
            present.add(box.id());
            pull(ship, pilot, object, box, caught, pulls);
        }
        caught.keySet().retainAll(present);
        return caught.size();
    }

    /** Folia: only what this thread may touch. */
    private static boolean isAnchor(Entity entity) {
        return entity instanceof Interaction && Bukkit.isOwnedByCurrentRegion(entity);
    }

    private static boolean catches(Location top, HeavyObject object, double gap, BeamPower power) {
        Location place = object.location();
        double x = place.getX() - top.getX();
        double z = place.getZ() - top.getZ();
        return x * x + z * z <= RADIUS * RADIUS && gap <= power.reach();
    }

    private void pull(
            Ship ship, Player pilot, HeavyObject object, CargoBox box, Map<UUID, Double> caught, boolean pulls) {
        Location top = ship.place();
        double inside = object.kind().height() + SPACE;
        double real = top.getY() - object.location().getY();
        double gap = caught.getOrDefault(box.id(), real);
        if (pulls) gap = closer(gap, inside, ship.beam().lift());
        caught.put(box.id(), gap);
        // On its way in or somewhere else it only hangs there
        if (pulls && real <= inside + ARRIVED && !this.yard.isBusy(box.id())) this.hatch.take(ship, box, pilot);
        Location target = top.subtract(0, gap, 0);
        object.tow(target, FOLLOW_SPEED, pilot.getUniqueId());
    }

    /** How far below the ship it hangs one tick later; it is never pushed down. */
    static double closer(double gap, double inside, double lift) {
        return Math.min(gap, Math.max(inside, gap - lift));
    }
}
