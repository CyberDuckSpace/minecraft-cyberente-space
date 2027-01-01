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

import org.joml.Vector3f;
import org.joml.Vector3fc;

/** How large the chickens of a duck are, so they fit its model. */
enum DuckSize {
    DUCK(2, 1.5, 0.4),
    /** Never grows. */
    CHICK(1, 1.4, 0.2);

    /** From the feet of a chicken to where the displays ride: a little behind its middle. */
    private static final Vector3fc SEAT = new Vector3f(0, 0.7f, -0.1f);

    private final double carrier;
    private final double plain;
    private final double draught;

    /**
     * @param carrier size of the chicken that takes the clicks; the one of the game is 0.7 blocks high
     * @param plain size of the one for those without the pack
     * @param draught how deep that one is in the water (blocks)
     */
    DuckSize(double carrier, double plain, double draught) {
        this.carrier = carrier;
        this.plain = plain;
        this.draught = draught;
    }

    double carrier() {
        return this.carrier;
    }

    double plain() {
        return this.plain;
    }

    double draught() {
        return this.draught;
    }

    /** From the feet of the carrier to where the displays ride. */
    Vector3fc seat() {
        return SEAT.mul((float) this.carrier, new Vector3f());
    }
}
