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
import lombok.AccessLevel;
import lombok.With;

/**
 * How far a player is with a mission. The rules without server and database. The mission can change between two starts,
 * e.g. have fewer stages or a lower goal.
 *
 * @param completed finished stages
 * @param active whether the next stage is accepted
 * @param delivered what is already done of it: items handed in, animals saved
 * @param rewardDue number of the stage whose items the player has not received yet, 0 for none
 * @param dailyStage which finished stage (counted from 1) was or will be the last one done as {@link DailyMission}, 0 for none
 * @param finishedAt when a stage was finished that needs a break afterwards, in milliseconds; 0 for never
 * @param tracked whether the player chose this one of the accepted missions, see {@link MissionRules#tracked}
 * @param usedMillis of the time limit of the accepted stage, see {@link Failing}
 * @param unlocked whether an admin has unlocked it, whatever it requires
 */
@With(AccessLevel.PACKAGE)
public record MissionProgress(
        int completed,
        boolean active,
        int delivered,
        int rewardDue,
        int dailyStage,
        long finishedAt,
        boolean tracked,
        long usedMillis,
        boolean unlocked) {

    static final MissionProgress NONE = new MissionProgress(0, false, 0, 0);

    /** After a finished stage the same mission cannot be accepted for this long. */
    static final long BREAK_MILLIS = 5 * 60 * 1000L;

    /** Never the daily mission and without a break. */
    MissionProgress(int completed, boolean active, int delivered, int rewardDue) {
        this(completed, active, delivered, rewardDue, 0, 0, false, 0, false);
    }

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

    /** How long the break still takes. A clock that was set back does not make it longer. */
    long waitMillis(long now) {
        if (this.active || this.finishedAt == 0) return 0;
        return Math.clamp(this.finishedAt + BREAK_MILLIS - now, 0, BREAK_MILLIS);
    }

    // region Daily mission
    /** Whether the accepted stage counts as the daily mission. */
    boolean isDaily() {
        return this.active && this.dailyStage == this.completed + 1;
    }

    /** Makes the accepted stage the daily mission. */
    MissionProgress asDaily() {
        if (!this.active) throw new IllegalStateException("nothing is accepted");
        return withDailyStage(this.completed + 1);
    }

    /** What finishing the accepted stage brings. */
    int coins(Mission mission) {
        return stage(mission).coins() * (isDaily() ? DailyMission.COIN_FACTOR : 1);
    }

    /** What the stage whose reward is due has brought. */
    int rewardCoins(Mission mission) {
        boolean daily = this.dailyStage > 0 && this.dailyStage == this.completed;
        return reward(mission).map(MissionStage::coins).orElse(0) * (daily ? DailyMission.COIN_FACTOR : 1);
    }
    // endregion

    /** Accepting twice changes nothing. */
    MissionProgress accept(Mission mission) {
        if (this.active || isFinished(mission)) return this;
        return withActive(true).withDelivered(0).withTracked(false).withUsedMillis(0);
    }

    /** Only an accepted stage can be the one that is tracked. */
    MissionProgress withTracked(boolean chosen) {
        return new MissionProgress(
                this.completed,
                this.active,
                this.delivered,
                this.rewardDue,
                this.dailyStage,
                this.finishedAt,
                this.active && chosen,
                this.usedMillis,
                this.unlocked);
    }

    /** Gives up the accepted stage. Finished stages, a due reward and the break stay as they are. */
    MissionProgress cancel() {
        return this.active ? withDailyStage(isDaily() ? 0 : this.dailyStage).over(this.completed) : this;
    }

    private MissionProgress over(int finished) {
        return withCompleted(finished)
                .withActive(false)
                .withDelivered(0)
                .withTracked(false)
                .withUsedMillis(0);
    }

    /** Like giving it up, but with a break. A daily mission is over for today. */
    MissionProgress fail(long now) {
        return this.active ? cancel().withFinishedAt(now) : this;
    }

    /** A break that takes this long from now on, at most {@link #BREAK_MILLIS}; 0 ends it. */
    MissionProgress withBreak(long millis, long now) {
        return withFinishedAt(millis == 0 ? 0 : now + millis - BREAK_MILLIS);
    }

    /**
     * Hands in items, never more than {@link #missing}; the last one finishes the stage.
     *
     * @param now the break starts, but not after the daily mission
     */
    MissionProgress deliver(Mission mission, int items, long now) {
        int missing = missing(mission);
        if (items < 0 || items > missing) {
            throw new IllegalArgumentException(items + " items, " + missing + " missing");
        }
        if (!this.active) return this;
        if (items < missing) return withDelivered(this.delivered + items);
        return over(this.completed + 1)
                .withRewardDue(stage(mission).number())
                .withFinishedAt(isDaily() ? this.finishedAt : now);
    }

    /**
     * The player has finished a stage of this mission with the party: that counts like one of their own. What they have
     * accepted themselves stays.
     *
     * @param now the break starts, but not after the daily mission
     */
    MissionProgress finishedInParty(boolean isDaily, long now) {
        return withCompleted(this.completed + 1)
                .withDailyStage(this.dailyStage == 0 ? 0 : this.dailyStage + 1)
                .withFinishedAt(isDaily ? this.finishedAt : now);
    }

    /** One more is done. Nothing changes if there is nothing to do. */
    MissionProgress advance(Mission mission, long now) {
        return this.active ? deliver(mission, 1, now) : this;
    }

    Optional<MissionStage> reward(Mission mission) {
        return this.rewardDue == 0 ? Optional.empty() : Optional.of(mission.stageAfter(this.rewardDue - 1));
    }
}
