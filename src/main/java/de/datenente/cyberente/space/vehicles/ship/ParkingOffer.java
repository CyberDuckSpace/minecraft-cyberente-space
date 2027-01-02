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
package de.datenente.cyberente.space.vehicles.ship;

/**
 * What a pilot is offered at the moment. It opens at once, but stays a while when it is no longer there, and reaches further once it
 * is open: so it does not flicker while somebody walks over the pad or the ship flies along the border.
 */
final class ParkingOffer {

    /** Where the ship would land. */
    enum Place {
        NONE,
        PAD,
        GROUND
    }

    /** So often something else has to be found, before the offer changes. */
    static final int PATIENCE = 2;

    /** How far to the side a pad is, until it is offered and as long as it is (blocks). */
    static final double PAD_NEAR = 48;

    static final double PAD_FAR = 64;

    /** So fast and so high ground is offered: who flies past does not look for it (blocks per tick, blocks). */
    static final double GROUND_SLOW = 0.15;

    static final double GROUND_FAST = 0.3;
    static final double GROUND_LOW = 40;
    static final double GROUND_HIGH = 48;

    private Place place = Place.NONE;
    private int others;

    Place place() {
        return this.place;
    }

    boolean isOpen() {
        return this.place != Place.NONE;
    }

    double padRange() {
        return isOpen() ? PAD_FAR : PAD_NEAR;
    }

    /**
     * Whether ground is worth a look.
     *
     * @param speed to the front, negative backwards
     * @param gap how high the ship is
     */
    boolean allowsGround(double speed, double gap) {
        return Math.abs(speed) <= (isOpen() ? GROUND_FAST : GROUND_SLOW)
                && gap <= (isOpen() ? GROUND_HIGH : GROUND_LOW);
    }

    /** What the last look has found. */
    void found(Place next) {
        if (next == this.place) {
            this.others = 0;
            return;
        }
        this.others++;
        if (isOpen() && this.others < PATIENCE) return;
        this.place = next;
        this.others = 0;
    }

    void close() {
        this.place = Place.NONE;
        this.others = 0;
    }
}
