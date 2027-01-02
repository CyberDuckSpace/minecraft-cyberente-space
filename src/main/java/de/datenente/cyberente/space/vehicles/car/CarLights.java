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

import de.datenente.cyberente.space.vehicles.bedrock.BedrockSignal;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

/**
 * The lights of one car or boat for Bedrock players: headlights in the dark, brake lights, and an engine that runs, all
 * only with a driver. The mod for Java works that out itself, with the same values.
 */
final class CarLights {

    /** At night under the open sky it is 4, in a lit street about 10. */
    static final int DARK = 7;

    /** The headlights go off only when it is this bright, so they do not flicker below street lamps. */
    static final int BRIGHT = 10;

    static final int BRIGHTNESS_INTERVAL_TICKS = 10;

    /** The brake lights stay on at least this long: tapping the brake does not send a packet each tick. */
    static final int BRAKE_TICKS = 6;

    private final IntSupplier brightness;
    private final IntConsumer signal;
    private boolean driven;
    private boolean dark;
    private int brakeTicks;
    private int ticks;

    /**
     * @param brightness how bright it is at the car, 0 to 15
     * @param signal gets the state after each tick, see {@link BedrockSignal#show}
     */
    CarLights(IntSupplier brightness, IntConsumer signal) {
        this.brightness = brightness;
        this.signal = signal;
    }

    /** One tick with a driver. */
    void drive(boolean braking) {
        if (!this.driven) {
            this.driven = true;
            this.dark = false;
            this.ticks = 0;
        }
        if (this.ticks++ % BRIGHTNESS_INTERVAL_TICKS == 0) look();
        this.brakeTicks = braking ? BRAKE_TICKS : Math.max(0, this.brakeTicks - 1);
        int state = BedrockSignal.DRIVEN;
        if (this.dark) state |= BedrockSignal.DARK;
        if (this.brakeTicks > 0) state |= BedrockSignal.BRAKING;
        this.signal.accept(state);
    }

    private void look() {
        int now = this.brightness.getAsInt();
        if (now <= DARK) this.dark = true;
        else if (now >= BRIGHT) this.dark = false;
    }

    /** Nobody drives. */
    void off() {
        if (!this.driven) return;
        this.driven = false;
        this.brakeTicks = 0;
        this.signal.accept(BedrockSignal.NOBODY);
    }
}
