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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import io.papermc.paper.math.Rotations;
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
}
