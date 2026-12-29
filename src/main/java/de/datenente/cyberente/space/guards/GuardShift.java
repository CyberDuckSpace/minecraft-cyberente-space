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
package de.datenente.cyberente.space.guards;

/** When a guard comes out of the ground and goes back into it. Counted in its steps. */
final class GuardShift {

    enum Phase {
        RISING,
        ON_DUTY,
        SINKING,
        GONE
    }

    /** What a guard has around it. */
    enum Situation {
        MONSTER,
        QUIET,
        /** No player to protect. */
        NOBODY
    }

    /** Two seconds: a warden takes longer, but a monster would be with the players by then. */
    static final int MOVE_STEPS = 20;

    /** Four seconds. */
    static final int QUIET_STEPS = 40;

    /** So far below it is out of sight (blocks). */
    static final double DEPTH = 2.9;

    private Phase phase = Phase.RISING;
    private int steps;

    Phase phase() {
        return this.phase;
    }

    /** @return the phase from now on */
    Phase next(Situation situation) {
        switch (this.phase) {
            case RISING -> after(MOVE_STEPS, Phase.ON_DUTY);
            case ON_DUTY -> {
                if (situation == Situation.NOBODY) enter(Phase.SINKING);
                else if (situation == Situation.MONSTER) this.steps = 0;
                else after(QUIET_STEPS, Phase.SINKING);
            }
            case SINKING -> after(MOVE_STEPS, Phase.GONE);
            case GONE -> {}
        }
        return this.phase;
    }

    private void after(int limit, Phase following) {
        if (++this.steps >= limit) enter(following);
    }

    private void enter(Phase following) {
        this.phase = following;
        this.steps = 0;
    }

    /** Blocks between its feet and the ground. */
    double depth() {
        return switch (this.phase) {
            case RISING -> DEPTH * (MOVE_STEPS - this.steps) / MOVE_STEPS;
            case ON_DUTY -> 0;
            case SINKING -> DEPTH * this.steps / MOVE_STEPS;
            case GONE -> DEPTH;
        };
    }
}
