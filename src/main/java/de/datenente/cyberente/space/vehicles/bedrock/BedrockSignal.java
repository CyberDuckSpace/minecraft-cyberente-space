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
package de.datenente.cyberente.space.vehicles.bedrock;

import de.datenente.cyberente.space.vehicles.model.TurretPose;
import io.papermc.paper.math.Rotations;
import org.bukkit.entity.ArmorStand;

/**
 * Tells the model that Bedrock players see what it cannot know: whether somebody drives, brakes or how dark it is, and
 * where the turret of an armoured car points.
 *
 * <p>The model is worn by an invisible armor stand and can only ask that one. So the state is the angle of its left leg:
 * nobody sees it, Geyser hands it on as the skin ID, and the resource pack reads it there ({@code state_variables} in
 * {@code scripts/bedrock_lights.py} and {@code scripts/bedrock_turret.py}): the state around Z, the turret around X and
 * Y. Packs that do not know it ignore it. Java players never get the armor stand.
 *
 * <p>Only something new costs a packet. On the region of the vehicle.
 */
public final class BedrockSignal {

    public static final int NOBODY = 0;

    // A state is a sum of these; the resource pack has the same numbers
    public static final int DRIVEN = 1;
    public static final int DARK = 2;
    public static final int BRAKING = 4;

    /** Degrees between two states. */
    static final int STEP = 10;

    /** While the turret turns, it is told this often (ticks). The pack turns it smoothly in between. */
    static final int AIM_TICKS = 2;

    private final ArmorStand bedrockBody;
    private int shown = NOBODY;
    private Aim aim = Aim.FORWARD;
    private TurretPose lastPose = TurretPose.REST;
    private int ticksSinceAim = AIM_TICKS;

    public BedrockSignal(ArmorStand bedrockBody) {
        this.bedrockBody = bedrockBody;
    }

    public void show(int state) {
        if (state == this.shown) return;
        this.shown = state;
        tell();
    }

    /** Where the turret is now, in every tick in which it may have turned and once when it is at rest. */
    public void aim(TurretPose pose) {
        boolean turns = !pose.equals(this.lastPose);
        this.lastPose = pose;
        this.ticksSinceAim++;
        Aim next = Aim.of(pose);
        // At rest the last step is never held back
        if (next.equals(this.aim) || turns && this.ticksSinceAim < AIM_TICKS) return;
        this.aim = next;
        this.ticksSinceAim = 0;
        tell();
    }

    private void tell() {
        this.bedrockBody.setLeftLegRotations(
                Rotations.ofDegrees(this.aim.sideDegrees(), this.aim.liftDegrees(), degrees(this.shown)));
    }

    /** In the middle of the step, so it does not matter how Geyser rounds. */
    static double degrees(int state) {
        return state == NOBODY ? 0 : state * STEP + STEP / 2.0;
    }

    /**
     * The turret in whole numbers, small enough for what Geyser keeps of an angle.
     *
     * @param side half of the degrees to the right
     * @param lift degrees down, from {@link #LEVEL}; 0 says nothing, then the turret points forward
     */
    record Aim(int side, int lift) {

        static final Aim FORWARD = new Aim(0, 0);

        private static final int LEVEL = 46;

        private static final int YAW_STEP = 2;

        private static final int SIDES = 360 / YAW_STEP;

        static Aim of(TurretPose pose) {
            int side = Math.floorMod(Math.round(pose.yaw() / YAW_STEP), SIDES);
            int down = Math.round(pose.barrelPitch());
            return side == 0 && down == 0 ? FORWARD : new Aim(side, down + LEVEL);
        }

        double sideDegrees() {
            return middle(this.side);
        }

        double liftDegrees() {
            return middle(this.lift);
        }

        /** As in {@link #degrees}. */
        private double middle(int angle) {
            return this.lift == 0 ? 0 : angle + 0.5;
        }
    }
}
