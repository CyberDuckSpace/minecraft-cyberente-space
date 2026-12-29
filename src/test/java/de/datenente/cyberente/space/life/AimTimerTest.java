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
package de.datenente.cyberente.space.life;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.datenente.cyberente.space.life.AimTimer.Step;
import org.junit.jupiter.api.Test;

class AimTimerTest {

    /** The tick of the next step of this kind; every tick is asked. */
    private static long when(AimTimer timer, long from, Step wanted) {
        for (long tick = from; tick < from + 200; tick++) {
            if (timer.next(tick, true) == wanted) return tick;
        }
        throw new AssertionError("never " + wanted);
    }

    @Test
    void thereIsTimeToStepAside() {
        AimTimer timer = new AimTimer(100);
        long begin = when(timer, 100, Step.BEGIN);
        long lock = when(timer, begin + 1, Step.LOCK);
        long shot = when(timer, lock + 1, Step.SHOOT);
        assertEquals(AimTimer.AIM_TICKS, shot - begin);
        assertTrue(shot - lock >= AimTimer.LOCK_TICKS - 1, "the aim is fixed before the shot");
        long next = when(timer, shot + 1, Step.BEGIN);
        assertTrue(next - shot >= AimTimer.PAUSE_TICKS);
    }

    @Test
    void whoHidesInTimeIsNotShotAt() {
        AimTimer timer = new AimTimer(0);
        long begin = when(timer, 0, Step.BEGIN);
        assertEquals(Step.AIM, timer.next(begin + 1, true));
        assertEquals(Step.WAIT, timer.next(begin + 2, false));
        assertEquals(Step.WAIT, timer.next(begin + 3, true), "it has to rest first");
    }

    @Test
    void aFixedAimIsShotAnyway() {
        AimTimer timer = new AimTimer(0);
        long lock = when(timer, 0, Step.LOCK);
        assertEquals(Step.HOLD, timer.next(lock + 1, false));
        assertEquals(Step.SHOOT, timer.next(lock + AimTimer.LOCK_TICKS, false));
    }

    /** Goals can be asked only every second tick. */
    @Test
    void missedTicksDoNotMatter() {
        AimTimer timer = new AimTimer(0);
        boolean hasLocked = false;
        for (long tick = 0; tick < 100; tick += 3) {
            Step step = timer.next(tick, true);
            hasLocked |= step == Step.LOCK;
            if (step == Step.SHOOT) {
                assertTrue(hasLocked);
                return;
            }
        }
        throw new AssertionError("no shot");
    }
}
