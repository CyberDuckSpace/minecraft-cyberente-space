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
package de.datenente.cyberente.space.missions;

import org.jspecify.annotations.Nullable;

/** Which ways of a mission matter right now: to the target, back with what was there, or both at the same time. */
public enum Trip {
    /** Everything is still out there. */
    OUT,
    /** Nothing is left at the target. */
    BACK,
    /** Some are on their way and others still out there, or nobody knows. */
    BOTH;

    /**
     * @param brought how many somebody is bringing back
     * @param missing how many the stage still needs, with those
     */
    public static Trip of(int brought, int missing) {
        if (brought <= 0) return OUT;
        return brought >= missing ? BACK : BOTH;
    }

    /** What is shown of the target; it stays if there is nowhere to bring anything. */
    @Nullable Way target(@Nullable Way target, Way delivery) {
        return this == BACK && !(delivery instanceof Way.OnSite) ? null : target;
    }

    /** What is shown of the delivery; it stays without a target. */
    @Nullable Way delivery(@Nullable Way target, Way delivery) {
        return this == OUT && target != null ? null : delivery;
    }
}
