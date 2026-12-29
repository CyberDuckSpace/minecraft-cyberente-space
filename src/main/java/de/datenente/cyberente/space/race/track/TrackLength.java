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

/** How long a lap is, and how many bends an own course of this length has. */
public enum TrackLength {
    SMALL("race.length.small", 270, 5, 6, 3),
    MEDIUM("race.length.medium", 480, 6, 9, 3),
    LARGE("race.length.large", 900, 8, 12, 2),
    HUGE("race.length.huge", 1650, 11, 16, 1);

    private final String messageKey;
    private final int blocks;
    private final int minCorners;
    private final int maxCorners;
    private final int usualLaps;

    TrackLength(String messageKey, int blocks, int minCorners, int maxCorners, int usualLaps) {
        this.messageKey = messageKey;
        this.blocks = blocks;
        this.minCorners = minCorners;
        this.maxCorners = maxCorners;
        this.usualLaps = usualLaps;
    }

    public String messageKey() {
        return this.messageKey;
    }

    /** Of one lap, about. */
    public int blocks() {
        return this.blocks;
    }

    int minCorners() {
        return this.minCorners;
    }

    int maxCorners() {
        return this.maxCorners;
    }

    public int usualLaps() {
        return this.usualLaps;
    }
}
