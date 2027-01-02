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
package de.datenente.cyberente.space.vehicles.engine;

/**
 * A sound that is played again and again while somebody drives. Everything goes evenly from standing to top speed.
 *
 * @param interval ticks until the next one starts, standing
 * @param fastInterval the same at top speed
 */
record EngineTone(
        String sound, int interval, int fastInterval, float volume, float fastVolume, float pitch, float fastPitch) {

    /** @param speed 0 = standing, 1 = top speed */
    int interval(float speed) {
        return Math.round(between(this.interval, this.fastInterval, speed));
    }

    float volume(float speed) {
        return between(this.volume, this.fastVolume, speed);
    }

    float pitch(float speed) {
        return between(this.pitch, this.fastPitch, speed);
    }

    private static float between(float slow, float fast, float speed) {
        return slow + (fast - slow) * speed;
    }
}
