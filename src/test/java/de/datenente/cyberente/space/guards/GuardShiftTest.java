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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.datenente.cyberente.space.guards.GuardShift.Phase;
import de.datenente.cyberente.space.guards.GuardShift.Situation;
import org.junit.jupiter.api.Test;

class GuardShiftTest {

    private final GuardShift shift = new GuardShift();

    private Phase steps(int steps, Situation situation) {
        for (int step = 0; step < steps; step++) this.shift.next(situation);
        return this.shift.phase();
    }

    @Test
    void comesSlowlyOutOfTheGround() {
        assertTrue(this.shift.depth() > GuardFigure.HEIGHT, "its head is out");
        double before = this.shift.depth();
        for (int step = 1; step < GuardShift.MOVE_STEPS; step++) {
            assertEquals(Phase.RISING, this.shift.next(Situation.MONSTER));
            assertTrue(this.shift.depth() < before);
            before = this.shift.depth();
        }
        assertEquals(Phase.ON_DUTY, this.shift.next(Situation.MONSTER));
        assertEquals(0, this.shift.depth());
    }

    @Test
    void staysAsLongAsThereAreMonsters() {
        steps(GuardShift.MOVE_STEPS, Situation.MONSTER);
        assertEquals(Phase.ON_DUTY, steps(1000, Situation.MONSTER));
    }

    @Test
    void sinksWhenItIsQuiet() {
        steps(GuardShift.MOVE_STEPS, Situation.MONSTER);
        assertEquals(Phase.ON_DUTY, steps(GuardShift.QUIET_STEPS - 1, Situation.QUIET));
        steps(1, Situation.MONSTER);
        assertEquals(Phase.ON_DUTY, steps(GuardShift.QUIET_STEPS - 1, Situation.QUIET), "the time starts again");
        assertEquals(Phase.SINKING, steps(1, Situation.QUIET));
        assertEquals(0, this.shift.depth());
        assertEquals(Phase.GONE, steps(GuardShift.MOVE_STEPS, Situation.QUIET));
        assertEquals(GuardShift.DEPTH, this.shift.depth());
    }

    @Test
    void sinksAtOnceWhenThePlayersAreGone() {
        steps(GuardShift.MOVE_STEPS, Situation.MONSTER);
        assertEquals(Phase.SINKING, steps(1, Situation.NOBODY));
    }
}
