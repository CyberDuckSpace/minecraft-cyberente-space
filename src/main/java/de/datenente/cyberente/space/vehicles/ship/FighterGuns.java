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
package de.datenente.cyberente.space.vehicles.ship;

import de.datenente.cyberente.space.vehicles.controls.VehicleTool;
import de.datenente.cyberente.space.vehicles.weapons.GunSight;
import de.datenente.cyberente.space.vehicles.weapons.RocketLauncher;
import de.datenente.cyberente.space.vehicles.weapons.VehicleLaser;
import java.util.List;
import org.bukkit.util.Vector;

/** What the fighter and the combat plane shoot with: the laser needs nothing, every rocket is an item. */
final class FighterGuns implements ShipAbility {
    private final VehicleTool laser;
    private final VehicleTool rockets;

    /** @param rail where the rockets hang */
    private FighterGuns(Ship ship, VehicleLaser.Strength strength, Vector rail) {
        GunSight sight = new GunSight(ship);
        this.laser = new VehicleLaser(ship, sight, strength).tool();
        this.rockets = new RocketLauncher(ship, sight, rail).tool();
    }

    static FighterGuns ofShip(Ship ship) {
        return new FighterGuns(ship, VehicleLaser.FIGHTER, RocketLauncher.WINGS);
    }

    static FighterGuns ofPlane(Ship ship) {
        return new FighterGuns(ship, VehicleLaser.COMBAT_PLANE, RocketLauncher.PLANE_WINGS);
    }

    @Override
    public List<VehicleTool> tools() {
        return List.of(this.laser, this.rockets);
    }
}
