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
package de.datenente.cyberente.space.race.room;

import de.datenente.cyberente.space.race.track.StartGrid;
import de.datenente.cyberente.space.race.track.TrackPlan;
import de.datenente.cyberente.space.rooms.StakeSettings;
import java.util.List;

/**
 * What whoever opens a race has chosen.
 *
 * @param stake everybody pays it before the start, 0 for nothing
 * @param isOpen whether everybody may come along, not only who is invited
 */
public record RaceSettings(TrackPlan plan, int laps, long stake, boolean isOpen)
        implements StakeSettings<RaceSettings> {

    public static final RaceSettings USUAL =
            new RaceSettings(TrackPlan.USUAL, TrackPlan.USUAL.length().usualLaps(), 0, true);

    public static final int MAX_LAPS = 5;

    /** To choose from. */
    public static final List<Long> STAKES = List.of(0L, 10L, 25L, 50L, 100L, 250L);

    @Override
    public int places() {
        return StartGrid.PLACES;
    }

    /** With the usual number of laps for another length. */
    public RaceSettings with(TrackPlan other) {
        int count = other.length() == this.plan.length()
                ? this.laps
                : other.length().usualLaps();
        return new RaceSettings(other, count, this.stake, this.isOpen);
    }

    public RaceSettings withNextLaps() {
        return new RaceSettings(this.plan, this.laps % MAX_LAPS + 1, this.stake, this.isOpen);
    }

    public RaceSettings withNextStake() {
        return new RaceSettings(this.plan, this.laps, nextStake(this.stake), this.isOpen);
    }

    public static long nextStake(long stake) {
        return STAKES.get((STAKES.indexOf(stake) + 1) % STAKES.size());
    }

    @Override
    public RaceSettings withoutStake() {
        return new RaceSettings(this.plan, this.laps, 0, this.isOpen);
    }

    public RaceSettings withOpen(boolean open) {
        return new RaceSettings(this.plan, this.laps, this.stake, open);
    }
}
