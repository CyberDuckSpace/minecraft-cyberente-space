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
package de.datenente.cyberente.space.town.residents;

import java.util.random.RandomGenerator;

/** When one chick of a row peeps without a reason. Less often than a duck quacks: a whole row is beside its mother. */
final class PeepTimer {

    /** Ticks between two peeps of a row (40 to 100 s). */
    static final int MIN_SILENCE = 800;

    static final int MAX_SILENCE = 2000;

    private final RandomGenerator random;
    private int left;

    PeepTimer(RandomGenerator random) {
        this.random = random;
        restart();
    }

    /** One step of {@link DuckWalk#STEP_TICKS}. */
    boolean isTime() {
        this.left -= DuckWalk.STEP_TICKS;
        if (this.left > 0) return false;
        restart();
        return true;
    }

    private void restart() {
        this.left = this.random.nextInt(MIN_SILENCE, MAX_SILENCE);
    }
}
