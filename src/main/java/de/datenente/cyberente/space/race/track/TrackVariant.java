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
package de.datenente.cyberente.space.race.track;

/** What is special about a course. */
public enum TrackVariant {
    LEVEL("race.variant.level", 5.5, false),
    HILLS("race.variant.hills", 5.5, true),
    NARROW("race.variant.narrow", 3.5, false);

    private final String messageKey;
    private final double halfWidth;
    private final boolean isHilly;

    TrackVariant(String messageKey, double halfWidth, boolean isHilly) {
        this.messageKey = messageKey;
        this.halfWidth = halfWidth;
        this.isHilly = isHilly;
    }

    public String messageKey() {
        return this.messageKey;
    }

    /** From the middle of the road to its edge. */
    double halfWidth() {
        return this.halfWidth;
    }

    HeightProfile heights(double length) {
        return this.isHilly ? HeightProfile.hilly(length) : HeightProfile.LEVEL;
    }
}
