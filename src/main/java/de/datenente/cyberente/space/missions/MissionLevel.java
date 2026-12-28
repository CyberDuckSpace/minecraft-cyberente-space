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

/**
 * The level of a player in one {@link MissionType}. It follows from the finished stages alone, so nothing is saved for it
 * and everything from before the levels counts.
 *
 * @param level from 1 to {@link #MAX}
 * @param finished stages of missions of this type
 * @param next how many are needed for the next level, 0 if there is none
 */
public record MissionLevel(int level, int finished, int next) {

    /** Finished stages for the levels from 2 on. */
    private static final int[] THRESHOLDS = {3, 7, 12, 18, 25, 33, 42, 52, 63};

    public static final int MAX = THRESHOLDS.length + 1;

    /** How many finished stages this level needs. */
    static int stages(int level) {
        return level <= 1 ? 0 : THRESHOLDS[level - 2];
    }

    public static MissionLevel of(int finished) {
        for (int index = 0; index < THRESHOLDS.length; index++) {
            if (finished < THRESHOLDS[index]) return new MissionLevel(index + 1, finished, THRESHOLDS[index]);
        }
        return new MissionLevel(MAX, finished, 0);
    }

    public boolean isHighest() {
        return this.next == 0;
    }
}
