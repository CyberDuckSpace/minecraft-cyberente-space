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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import de.datenente.cyberente.space.vehicles.car.Car;
import de.datenente.cyberente.space.vehicles.model.TurretPose;
import io.papermc.paper.math.Rotations;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.entity.ArmorStand;
import org.junit.jupiter.api.Test;

class BedrockSignalTest {

    private final ArmorStand stand = mock(ArmorStand.class);
    private final BedrockSignal signal = new BedrockSignal(this.stand);

    @Test
    void onlyANewStateIsSent() {
        this.signal.show(BedrockSignal.NOBODY);
        verify(this.stand, never()).setLeftLegRotations(any());
        this.signal.show(BedrockSignal.DRIVEN);
        this.signal.show(BedrockSignal.DRIVEN);
        verify(this.stand, times(1)).setLeftLegRotations(Rotations.ofDegrees(0, 0, 15));
        this.signal.show(BedrockSignal.NOBODY);
        verify(this.stand, times(1)).setLeftLegRotations(Rotations.ofDegrees(0, 0, 0));
    }

    /** The resource pack reads the state like this, from the two digits that Geyser keeps for Z. */
    @Test
    void everyStateFitsIntoTheNumber() {
        int all = BedrockSignal.DRIVEN | BedrockSignal.DARK | BedrockSignal.BRAKING;
        for (int state = 0; state <= all; state++) {
            int skinId = (int) BedrockSignal.degrees(state) % 100;
            assertEquals(state, skinId / BedrockSignal.STEP % 10);
        }
    }

    // region Turret
    private final List<Rotations> sent = new ArrayList<>();

    private void record() {
        doAnswer(call -> this.sent.add(call.getArgument(0))).when(this.stand).setLeftLegRotations(any());
    }

    /** What Geyser makes of the leg (ArmorStandEntity): whole degrees between -180 and 180, two digits each. */
    private static int skinId(Rotations leg) {
        int id = 0;
        int hundreds = 0;
        for (double angle : new double[] {leg.x(), leg.y(), leg.z()}) {
            int degrees = (int) Car.wrap((float) angle);
            assertTrue(degrees >= 0, "a sign would be lost: " + leg);
            hundreds = hundreds * 2 + (degrees >= 100 ? 1 : 0);
            id = id * 100 + degrees % 100;
        }
        return hundreds * 1_000_000 + id;
    }

    /** The resource pack reads it like this, see variables() in scripts/bedrock_turret.py. */
    private static TurretPose read(int skinId) {
        int aim = skinId / 100;
        int side = aim / 100;
        int lift = aim % 100;
        if (lift == 0) return TurretPose.REST;
        return new TurretPose(Car.wrap((side >= 400 ? side - 300 : side) * 2), lift - 46);
    }

    @Test
    void thePackReadsEveryDirection() {
        record();
        this.signal.show(BedrockSignal.DRIVEN | BedrockSignal.BRAKING);
        for (float yaw = -180; yaw <= 180; yaw += 0.7f) {
            for (float pitch : new float[] {-45f, -20.4f, 0f, 0.3f, 13f, 20f, 45f}) {
                TurretPose pose = new TurretPose(yaw, pitch);
                // The second time it is at rest
                this.signal.aim(pose);
                this.signal.aim(pose);
                int skinId = skinId(this.sent.getLast());
                TurretPose read = read(skinId);
                assertTrue(Math.abs(Car.wrap(read.yaw() - yaw)) <= 1.01, pose + " is " + read);
                assertEquals(pose.barrelPitch(), read.pitch(), 0.51, pose + " is " + read);
                assertEquals(5, skinId / BedrockSignal.STEP % 10, "the state of the lights");
            }
        }
    }

    @Test
    void aTurretThatRestsTellsNothing() {
        for (int tick = 0; tick < 20; tick++) this.signal.aim(TurretPose.REST);
        verify(this.stand, never()).setLeftLegRotations(any());
    }

    @Test
    void whileItTurnsEverySecondTickIsEnoughAndTheLastStepIsNotLost() {
        record();
        TurretPose pose = TurretPose.REST;
        for (int tick = 0; tick < 15; tick++) {
            pose = pose.towards(90, 10);
            this.signal.aim(pose);
        }
        // 90 degrees with 9 in each tick
        assertEquals(6, this.sent.size());
        assertEquals(new TurretPose(90, 10), read(skinId(this.sent.getLast())));
        this.signal.aim(pose);
        assertEquals(6, this.sent.size());
    }

    @Test
    void lightsAndTurretDoNotForgetEachOther() {
        record();
        this.signal.aim(new TurretPose(90, 0));
        this.signal.show(BedrockSignal.DRIVEN);
        assertEquals(Rotations.ofDegrees(45.5, 46.5, 15), this.sent.getLast());
        this.signal.show(BedrockSignal.NOBODY);
        assertEquals(Rotations.ofDegrees(45.5, 46.5, 0), this.sent.getLast());
    }

    @Test
    void backInFrontItSaysNothingMore() {
        record();
        this.signal.aim(new TurretPose(90, 0));
        this.signal.aim(TurretPose.REST);
        this.signal.aim(TurretPose.REST);
        assertEquals(Rotations.ofDegrees(0, 0, 0), this.sent.getLast());
    }
    // endregion
}
