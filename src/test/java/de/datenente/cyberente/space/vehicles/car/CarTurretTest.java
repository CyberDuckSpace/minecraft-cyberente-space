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
package de.datenente.cyberente.space.vehicles.car;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.space.vehicles.model.CarModelsTest;
import de.datenente.cyberente.space.vehicles.model.TurretPose;
import de.datenente.cyberente.space.vehicles.weapons.ArmedVehicle;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class CarTurretTest {

    private static final double DELTA = 1e-4;

    private final CarTurret turret =
            new CarTurret(CarModelsTest.MODELS.orDefault("armored").turret());
    private final Player driver = mock();

    private void look(float yaw, float pitch) {
        when(this.driver.getYaw()).thenReturn(yaw);
        when(this.driver.getPitch()).thenReturn(pitch);
    }

    private void follow(int ticks, float carYaw) {
        for (int tick = 0; tick < ticks; tick++) this.turret.follow(this.driver, carYaw);
    }

    @ParameterizedTest
    @CsvSource({"0,90,9", "0,-90,-9", "0,5,5", "175,-175,-176", "-175,175,176", "-178,178,178", "90,-91,99", "90,-89,81"
    })
    void turnsOnTheShortWayButNotFasterThanItCan(float from, float to, float expected) {
        assertEquals(expected, new TurretPose(from, 0f).towards(to, 0f).yaw(), DELTA);
    }

    @Test
    void halfATurnTakesASecond() {
        look(180f, 0f);
        follow(19, 0f);
        assertEquals(171f, Math.abs(this.turret.pose().yaw()), DELTA);
        follow(1, 0f);
        assertEquals(180f, Math.abs(this.turret.pose().yaw()), DELTA);
        follow(5, 0f);
        assertEquals(180f, Math.abs(this.turret.pose().yaw()), DELTA);
    }

    @ParameterizedTest
    @CsvSource({"90,45", "-90,-45", "30,30", "-45,-45"})
    void goesOnlyALittleUpAndDown(float view, float expected) {
        look(0f, view);
        follow(1, 0f);
        assertEquals(Math.signum(view) * TurretPose.MAX_TURN, this.turret.pose().pitch(), DELTA);
        follow(20, 0f);
        assertEquals(expected, this.turret.pose().pitch(), DELTA);
    }

    @Test
    void theBarrelStaysAboveTheRoofWhileTheShotGoesLower() {
        TurretPose low = new TurretPose(0f, 45f);
        assertEquals(20f, low.barrelPitch(), DELTA);
        assertEquals(-Math.sin(Math.toRadians(45)), low.direction().y, DELTA);
        assertEquals(-45f, new TurretPose(0f, -45f).barrelPitch(), DELTA);
    }

    /** What the driver sees is where the shot goes, but only when the turret has got there. */
    @Test
    void pointsWhereTheDriverLooks() {
        for (float carYaw : new float[] {0f, 70f, -170f}) {
            for (float view : new float[] {-120f, 10f, 179f, -180f}) {
                look(view, 20f);
                follow(40, carYaw);
                Vector eyes = new Location(null, 0, 0, 0, view, 20f).getDirection();
                assertEquals(0, eyes.distance(this.turret.direction(carYaw)), DELTA, carYaw + " " + view);
            }
        }
    }

    @Test
    void theShotDoesNotOvertakeTheTurret() {
        look(90f, 0f);
        follow(1, 0f);
        Vector after = new Location(null, 0, 0, 0, TurretPose.MAX_TURN, 0f).getDirection();
        assertEquals(0, after.distance(this.turret.direction(0f)), DELTA);
    }

    @Test
    void theMuzzleTurnsAlong() {
        Location car = new Location(null, 10, 60, 10, 0f, 0f);
        Vector muzzle = this.turret.muzzle();
        assertEquals(
                0,
                new Vector(10, 62.27, 11.2)
                        .distance(this.turret.mount(car.clone(), muzzle).toVector()),
                DELTA);
        // To the right of a car that looks to +Z is -X, the turret turns around z = -0.15
        look(90f, 0f);
        follow(20, 0f);
        assertEquals(
                0,
                new Vector(8.65, 62.27, 9.85)
                        .distance(this.turret.mount(car.clone(), muzzle).toVector()),
                DELTA);
        look(180f, -45f);
        follow(20, 0f);
        Vector up = this.turret.mount(car.clone(), muzzle).toVector();
        assertTrue(up.getY() > 62.8 && up.getZ() < 9, up.toString());
        // The rockets leave from both sides of it
        Vector left = this.turret.mount(car.clone(), this.turret.rockets()).toVector();
        assertEquals(0.6, left.distance(up), DELTA);
        assertEquals(9.4, left.getX(), DELTA);
    }

    @Test
    void theFighterStillShootsOnlyForwards() {
        ArmedVehicle ship = mock();
        Vector front = new Vector(0, 0, 1);
        Vector behind = new Vector(0, 0, -1);
        when(ship.forward()).thenReturn(front);
        when(ship.aim(behind)).thenCallRealMethod();
        assertEquals(front, ship.aim(behind));
    }
}
