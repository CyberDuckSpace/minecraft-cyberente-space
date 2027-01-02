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
package de.datenente.cyberente.space.vacuum;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class AirLeftTest {

    private static final int AIR = 3;

    private final AirLeft left = new AirLeft(AIR);

    private void hold(AirLeft.Step expected, int times) {
        for (int second = 0; second < times; second++) assertEquals(expected, this.left.hold(), "second " + second);
    }

    @Test
    void theAirRunsOutAfterTheGrace() {
        this.left.arrive(2);
        hold(AirLeft.Step.GRACE, 2);
        assertEquals(1, this.left.share());
        hold(AirLeft.Step.RUNNING_OUT, AIR);
        assertEquals(0, this.left.share());
        hold(AirLeft.Step.SUFFOCATING, 5);
    }

    @Test
    void aSafePlaceFillsTheLungs() {
        hold(AirLeft.Step.RUNNING_OUT, AIR);
        this.left.breathe();
        assertEquals(AIR, this.left.airSeconds());
        hold(AirLeft.Step.RUNNING_OUT, AIR);
    }

    @Test
    void nobodyDiesOfItTwiceInARow() {
        this.left.spare();
        this.left.arrive(1);
        hold(AirLeft.Step.GRACE, 1);
        hold(AirLeft.Step.RUNNING_OUT, AIR);
        hold(AirLeft.Step.SPARED, 10);
        this.left.breathe();
        hold(AirLeft.Step.RUNNING_OUT, AIR);
        hold(AirLeft.Step.SUFFOCATING, 1);
    }

    @Test
    void onlyOutsideIsDangerous() {
        assertEquals(Exposure.SAFE, Exposure.of(true, false));
        assertEquals(Exposure.SAFE, Exposure.of(true, true));
        assertEquals(Exposure.SHELTERED, Exposure.of(false, true));
        assertEquals(Exposure.OUTSIDE, Exposure.of(false, false));
    }
}
