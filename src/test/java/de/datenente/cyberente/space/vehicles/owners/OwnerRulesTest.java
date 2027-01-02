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
package de.datenente.cyberente.space.vehicles.owners;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Duration;
import java.util.OptionalLong;
import org.junit.jupiter.api.Test;

class OwnerRulesTest {

    private static final long MINUTE = 60_000;

    /** Ten hours after the beginning of time. */
    private static final long START = 600 * MINUTE;

    private final OwnerRules rules = new OwnerRules(Duration.ofMinutes(30), Duration.ofMinutes(5), START);

    private long freeAt(long usedAt, long leftAt) {
        return this.rules.freeAt(usedAt, OptionalLong.of(leftAt));
    }

    @Test
    void anOwnerOnTheServerHasHalfAnHour() {
        assertEquals(START + 40 * MINUTE, this.rules.freeAt(START + 10 * MINUTE, OptionalLong.empty()));
    }

    @Test
    void whoeverLeavesHasFiveMinutesToComeBack() {
        assertEquals(START + 15 * MINUTE, freeAt(START + 10 * MINUTE, START + 10 * MINUTE));
    }

    @Test
    void leavingDoesNotMakeTheTimeLonger() {
        assertEquals(START + 30 * MINUTE, freeAt(START, START + 28 * MINUTE));
    }

    @Test
    void aRestartGivesTheFiveMinutesOnlyToThoseItThrewOut() {
        assertEquals(START + 5 * MINUTE, freeAt(START - MINUTE, START - MINUTE));
        assertEquals(START - 55 * MINUTE, freeAt(START - 60 * MINUTE, START - 60 * MINUTE));
    }

    @Test
    void theTimeGoesOnWhileTheServerIsDown() {
        assertEquals(START - 10 * MINUTE, freeAt(START - 40 * MINUTE, START - MINUTE));
    }
}
