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
package de.datenente.cyberente.space.town.missions;

import de.datenente.cyberente.space.town.missions.PondCourse.Gate;
import de.datenente.cyberente.space.town.missions.PondCourse.Point;
import java.util.OptionalLong;
import org.jspecify.annotations.Nullable;

/** How far a boat is in its lap. The clock starts at the first gate. Without server; only on the thread of the boat. */
final class PondLap {

    /** What happened at a step. */
    enum Event {
        NONE,
        STARTED,
        GATE,
        FINISHED,
        /** From the start again. */
        TOO_SLOW
    }

    private final PondCourse course;
    private final long limitMillis;

    /** Null until the boat moves. */
    private @Nullable Point last;

    private int next;
    private long startedAt;
    private long lastMillis;

    PondLap(PondCourse course, long limitMillis) {
        this.course = course;
        this.limitMillis = limitMillis;
    }

    /** The boat is here now. */
    Event move(Point now, long millis) {
        Point before = this.last;
        this.last = now;
        if (this.next > 0 && millis - this.startedAt > this.limitMillis) {
            restart();
            return Event.TOO_SLOW;
        }
        if (before == null || !nextGate().isCrossed(before, now)) return Event.NONE;
        this.next++;
        if (this.next == 1) {
            this.startedAt = millis;
            return Event.STARTED;
        }
        if (this.next < this.course.gates().size()) return Event.GATE;
        this.lastMillis = millis - this.startedAt;
        restart();
        return Event.FINISHED;
    }

    /** How long the last finished lap took. */
    long lastMillis() {
        return this.lastMillis;
    }

    void restart() {
        this.next = 0;
    }

    Gate nextGate() {
        return this.course.gates().get(this.next);
    }

    /** From 1. */
    int nextNumber() {
        return this.next + 1;
    }

    int gates() {
        return this.course.gates().size();
    }

    /** Empty before the start. */
    OptionalLong leftMillis(long millis) {
        return this.next == 0
                ? OptionalLong.empty()
                : OptionalLong.of(Math.max(0, this.limitMillis - (millis - this.startedAt)));
    }
}
