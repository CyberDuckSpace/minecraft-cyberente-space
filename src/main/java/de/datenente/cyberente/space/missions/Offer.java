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

import java.util.List;

/**
 * A mission in the menu of a leader.
 *
 * @param missing what a locked one still needs, otherwise empty
 * @param waitMillis how long the break still takes, otherwise 0
 */
public record Offer(Assignment assignment, State state, List<Requirement.Missing> missing, long waitMillis) {

    enum State {
        /** The player works on it. */
        ACTIVE,
        /** It can be accepted. */
        OPEN,
        /** It can be accepted and is the {@link DailyMission}. */
        DAILY,
        /** It was finished a moment ago. */
        BREAK,
        LOCKED,
        /** The player has {@link MissionRules#MAX_ACCEPTED} missions already. */
        FULL,
        /** All stages are done and it does not repeat. */
        FINISHED
    }

    Mission mission() {
        return this.assignment.mission();
    }

    boolean isAcceptable() {
        return this.state == State.OPEN || this.state == State.DAILY;
    }
}
