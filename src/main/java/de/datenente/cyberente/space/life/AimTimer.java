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

/** When a raider aims and shoots, in ticks: the place is fixed a moment before the shot, so whoever moves is missed. */
final class AimTimer {

    /** From the first sound to the shot. */
    static final int AIM_TICKS = 24;

    /** The aim does not follow any more this long before the shot. */
    static final int LOCK_TICKS = 7;

    static final int PAUSE_TICKS = 45;

    enum Step {
        WAIT,
        /** Begins to aim. */
        BEGIN,
        /** Follows the target. */
        AIM,
        /** Remembers where the target is now. */
        LOCK,
        /** The aim stays. */
        HOLD,
        SHOOT
    }

    private long ready;
    private long begun = -1;
    private boolean isLocked;

    AimTimer(long now) {
        this.ready = now + AIM_TICKS;
    }

    /**
     * Goals are not asked every tick.
     *
     * @param canSee whether the target is in sight and in range; a raider that has fixed its aim shoots anyway
     */
    Step next(long now, boolean canSee) {
        if (this.begun < 0) {
            if (now < this.ready || !canSee) return Step.WAIT;
            this.begun = now;
            return Step.BEGIN;
        }
        long aimed = now - this.begun;
        if (this.isLocked) {
            if (aimed < AIM_TICKS) return Step.HOLD;
            rest(now);
            return Step.SHOOT;
        }
        if (!canSee) {
            rest(now);
            return Step.WAIT;
        }
        if (aimed < AIM_TICKS - LOCK_TICKS) return Step.AIM;
        this.isLocked = true;
        return Step.LOCK;
    }

    private void rest(long now) {
        this.begun = -1;
        this.isLocked = false;
        this.ready = now + PAUSE_TICKS;
    }
}
