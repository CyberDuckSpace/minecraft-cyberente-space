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
package de.datenente.cyberente.space.tour;

import static org.junit.jupiter.api.Assertions.assertEquals;

import de.datenente.cyberente.space.tour.TourProgress.Action;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class TourProgressTest {

    private final TourProgress progress = new TourProgress(2);

    @Test
    void heTellsSomethingAtEachStopAndLetsTheGuestLook() {
        List<Action> actions = new ArrayList<>();
        Action last = null;
        for (int i = 0; i < 100 && last != Action.FINISH; i++) {
            Action action = this.progress.next(i != 0 && last != Action.GO_ON, 3);
            if (action != last) actions.add(action);
            last = action;
        }
        assertEquals(
                List.of(
                        Action.WALK,
                        Action.TELL,
                        Action.WAIT,
                        Action.GO_ON,
                        Action.WALK,
                        Action.TELL,
                        Action.WAIT,
                        Action.FINISH),
                actions);
    }

    @Test
    void heWaitsUntilTheGuestIsReallyClose() {
        assertEquals(Action.WALK, this.progress.next(false, 6));
        assertEquals(Action.WAIT, this.progress.next(false, 6.1));
        assertEquals(Action.WAIT, this.progress.next(false, 5));
        assertEquals(Action.WALK, this.progress.next(false, 4.5));
        assertEquals(Action.WALK, this.progress.next(false, 5));
    }

    /** Nothing is told to somebody who is not there. */
    @Test
    void heTellsOnlyWhenTheGuestHasArrived() {
        assertEquals(Action.WAIT, this.progress.next(true, 20));
        assertEquals(Action.TELL, this.progress.next(true, 2));
    }

    @Test
    void heCallsAndGivesUpAfterAMinute() {
        int calls = 0;
        int runs = 0;
        Action action = Action.WAIT;
        while (action != Action.GIVE_UP) {
            action = this.progress.next(false, Double.POSITIVE_INFINITY);
            if (action == Action.CALL) calls++;
            runs++;
        }
        assertEquals(60 * 20 / TourProgress.PERIOD_TICKS, runs);
        assertEquals(7, calls);
    }

    @Test
    void aStopCanBeSkippedOnTheWayAndWhileHeTells() {
        assertEquals(Action.WALK, this.progress.next(false, 3));
        assertEquals(Action.GO_ON, this.progress.skip());
        assertEquals(1, this.progress.stop());
        assertEquals(Action.TELL, this.progress.next(true, 3));
        assertEquals(Action.FINISH, this.progress.skip());
    }

    /** He tells about the stop after a skipped one as usual. */
    @Test
    void nothingIsLeftOfASkippedStop() {
        assertEquals(Action.TELL, this.progress.next(true, 3));
        assertEquals(Action.GO_ON, this.progress.skip());
        assertEquals(Action.WALK, this.progress.next(false, 3));
        assertEquals(Action.TELL, this.progress.next(true, 3));
    }

    /** With a task or a long talk at the stop. */
    @Test
    void heGoesOnOnceThereIsNothingLeftToDo() {
        assertEquals(Action.TELL, this.progress.next(true, 3, true));
        for (int i = 0; i < 100; i++) assertEquals(Action.WAIT, this.progress.next(true, 3, true));
        assertEquals(Action.GO_ON, this.progress.next(true, 3, false));
    }
}
