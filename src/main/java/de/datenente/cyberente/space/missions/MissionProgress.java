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

import java.util.Optional;

/**
 * How far a player is with a mission. The rules without server and database. The mission can change between two starts,
 * e.g. have fewer stages or a lower goal.
 *
 * @param completed finished stages
 * @param active whether the next stage is accepted
 * @param delivered what is already done of it: items handed in, animals saved
 * @param rewardDue number of the stage whose items the player has not received yet, 0 for none
 */
public record MissionProgress(int completed, boolean active, int delivered, int rewardDue) {

    static final MissionProgress NONE = new MissionProgress(0, false, 0, 0);

    /** The active stage, or the next one. */
    MissionStage stage(Mission mission) {
        return mission.stageAfter(this.completed);
    }

    /** At least one while a stage is active: handing in finishes it. */
    int missing(Mission mission) {
        return this.active ? Math.max(1, stage(mission).goal() - this.delivered) : 0;
    }

    /** There is nothing left to do. */
    boolean isFinished(Mission mission) {
        return !this.active
                && !mission.repeatLast()
                && this.completed >= mission.stages().size();
    }

    /** Accepting twice changes nothing. */
    MissionProgress accept(Mission mission) {
        if (this.active || isFinished(mission)) return this;
        return new MissionProgress(this.completed, true, 0, this.rewardDue);
    }

    /** Hands in items, never more than {@link #missing}; the last one finishes the stage. */
    MissionProgress deliver(Mission mission, int items) {
        int missing = missing(mission);
        if (items < 0 || items > missing) {
            throw new IllegalArgumentException(items + " items, " + missing + " missing");
        }
        if (!this.active) return this;
        if (items < missing) {
            return new MissionProgress(this.completed, true, this.delivered + items, this.rewardDue);
        }
        return new MissionProgress(this.completed + 1, false, 0, stage(mission).number());
    }

    /** One more is done. Nothing changes if there is nothing to do. */
    MissionProgress advance(Mission mission) {
        return this.active ? deliver(mission, 1) : this;
    }

    Optional<MissionStage> reward(Mission mission) {
        return this.rewardDue == 0 ? Optional.empty() : Optional.of(mission.stageAfter(this.rewardDue - 1));
    }

    MissionProgress withRewardDue(int stage) {
        return new MissionProgress(this.completed, this.active, this.delivered, stage);
    }
}
