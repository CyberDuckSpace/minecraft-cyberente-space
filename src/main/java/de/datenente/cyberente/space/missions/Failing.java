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

import java.util.Set;

/**
 * When a {@link Mission} fails: then the accepted stage is over for everybody who works on it, without a reward and with the
 * usual break.
 *
 * @param limitMillis for a stage nearby, see {@link #limitMillis(MissionStage)}; only the time in which somebody works on it counts; 0 for none
 * @param reasons what else ends it
 */
public record Failing(long limitMillis, Set<FailReason> reasons) {

    /** So far away the time in the file is enough (blocks). */
    private static final int NEAR = 150;

    /** Two minutes for 100 blocks. */
    private static final long MILLIS_PER_BLOCK = 1200;

    public static final Failing NEVER = new Failing(0, Set.of());

    public boolean hasLimit() {
        return this.limitMillis > 0;
    }

    /** The time for a stage: more for a far one, there and back on foot with somebody who follows slowly. */
    long limitMillis(MissionStage stage) {
        Distance distance = stage.distance();
        if (!hasLimit() || distance == null) return this.limitMillis;
        return this.limitMillis + Math.max(0, distance.to() - NEAR) * MILLIS_PER_BLOCK;
    }

    public boolean isOn(FailReason reason) {
        return this.reasons.contains(reason);
    }
}
