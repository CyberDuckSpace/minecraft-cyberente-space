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
package de.datenente.cyberente.space.vehicles.model;

import de.datenente.cyberente.space.vehicles.car.Car;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Where the turret of an armoured car points, seen from the car.
 *
 * @param yaw degrees from the front of the car, above 0 = to the right, -180 to 180
 * @param pitch degrees, above 0 = down, like the view of a player
 */
public record TurretPose(float yaw, float pitch) {

    /** 180 degrees per second. */
    public static final float MAX_TURN = 9f;

    /** Up and down. */
    static final float MAX_PITCH = 45f;

    /** The barrel is drawn no lower than this: further down it would go through the edge of the roof. */
    private static final float LOWEST_BARREL = 20f;

    public static final TurretPose REST = new TurretPose(0f, 0f);

    /** One tick further on the short way to where the driver looks; angles like in this pose. */
    public TurretPose towards(float wantedYaw, float wantedPitch) {
        float turn = Math.clamp(Car.wrap(wantedYaw - this.yaw), -MAX_TURN, MAX_TURN);
        float lift = Math.clamp(Math.clamp(wantedPitch, -MAX_PITCH, MAX_PITCH) - this.pitch, -MAX_TURN, MAX_TURN);
        return new TurretPose(Car.wrap(this.yaw + turn), this.pitch + lift);
    }

    /** Where the cannon points if the front of the car is +Z and its left side +X. */
    public Vector3f direction() {
        return turnedBase().rotateX((float) Math.toRadians(this.pitch)).transform(new Vector3f(0f, 0f, 1f));
    }

    /** How a part is drawn: the whole turret turns, only the cannon also goes up and down. */
    Quaternionf turned(CarModel.TurretPart part) {
        Quaternionf turned = turnedBase();
        return part == CarModel.TurretPart.GUN ? turned.rotateX((float) Math.toRadians(barrelPitch())) : turned;
    }

    public float barrelPitch() {
        return Math.min(this.pitch, LOWEST_BARREL);
    }

    private Quaternionf turnedBase() {
        return new Quaternionf().rotationY((float) Math.toRadians(-this.yaw));
    }
}
