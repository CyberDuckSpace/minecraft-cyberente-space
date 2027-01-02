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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.datenente.cyberente.space.vehicles.bedrock.BedrockSignal;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class CarLightsTest {

    private static final int DAY = 15;
    private static final int NIGHT = 4;

    private int brightness = DAY;
    private int looks;
    private final List<Integer> states = new ArrayList<>();
    private final CarLights lights = new CarLights(
            () -> {
                this.looks++;
                return this.brightness;
            },
            this.states::add);

    private int drive(int ticks, boolean braking) {
        for (int tick = 0; tick < ticks; tick++) this.lights.drive(braking);
        return this.states.getLast();
    }

    @Test
    void headlightsAreOnInTheDark() {
        assertEquals(BedrockSignal.DRIVEN, drive(1, false));
        this.brightness = NIGHT;
        assertEquals(BedrockSignal.DRIVEN | BedrockSignal.DARK, drive(CarLights.BRIGHTNESS_INTERVAL_TICKS, false));
        this.brightness = DAY;
        assertEquals(BedrockSignal.DRIVEN, drive(CarLights.BRIGHTNESS_INTERVAL_TICKS, false));
    }

    @Test
    void theyAreOnAtOnceForANewDriver() {
        this.brightness = NIGHT;
        assertEquals(BedrockSignal.DRIVEN | BedrockSignal.DARK, drive(1, false));
        this.lights.off();
        this.brightness = DAY;
        assertEquals(BedrockSignal.DRIVEN, drive(1, false));
    }

    @Test
    void theyDoNotFlickerBelowStreetLamps() {
        this.brightness = NIGHT;
        drive(1, false);
        this.brightness = CarLights.BRIGHT - 1;
        assertEquals(BedrockSignal.DRIVEN | BedrockSignal.DARK, drive(CarLights.BRIGHTNESS_INTERVAL_TICKS, false));
        this.brightness = CarLights.BRIGHT;
        drive(CarLights.BRIGHTNESS_INTERVAL_TICKS, false);
        this.brightness = CarLights.DARK + 1;
        assertEquals(BedrockSignal.DRIVEN, drive(CarLights.BRIGHTNESS_INTERVAL_TICKS, false));
    }

    @Test
    void theLightLevelIsAskedForTwiceASecond() {
        drive(20, false);
        assertEquals(2, this.looks);
    }

    @Test
    void brakeLightsStayOnForAMoment() {
        assertEquals(BedrockSignal.DRIVEN | BedrockSignal.BRAKING, drive(1, true));
        assertEquals(BedrockSignal.DRIVEN | BedrockSignal.BRAKING, drive(CarLights.BRAKE_TICKS - 1, false));
        assertEquals(BedrockSignal.DRIVEN, drive(1, false));
    }

    @Test
    void everythingIsOffWithoutADriver() {
        this.brightness = NIGHT;
        drive(1, true);
        this.lights.off();
        assertEquals(BedrockSignal.NOBODY, this.states.getLast());
        int told = this.states.size();
        this.lights.off();
        assertEquals(told, this.states.size());
        // The next driver does not start with the brake lights of the last one
        assertEquals(BedrockSignal.DRIVEN | BedrockSignal.DARK, drive(1, false));
    }

    @Test
    void brakingIsAgainstTheDirection() {
        assertTrue(Car.isBraking(0.4, false, true));
        assertTrue(Car.isBraking(-0.2, true, false));
        assertFalse(Car.isBraking(0.4, true, false));
        assertFalse(Car.isBraking(-0.2, false, true));
        assertFalse(Car.isBraking(0, false, true));
        assertFalse(Car.isBraking(0.4, false, false));
        assertFalse(Car.isBraking(0.4, true, true));
    }
}
