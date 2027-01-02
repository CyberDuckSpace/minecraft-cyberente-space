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
package de.datenente.cyberente.space.town.pond;

import de.datenente.cyberente.space.race.room.RaceSettings;
import de.datenente.cyberente.space.race.track.StartGrid;
import de.datenente.cyberente.space.rooms.StakeSettings;

/**
 * What whoever opens a race on the pond has chosen.
 *
 * @param pond where it is
 * @param stake everybody pays it before the start, 0 for nothing
 * @param isOpen whether everybody may come along, or only who is invited
 */
public record PondSettings(PondPlace pond, int laps, long stake, boolean isOpen)
        implements StakeSettings<PondSettings> {

    private static final int MAX_LAPS = 3;

    static PondSettings usual(PondPlace pond) {
        return new PondSettings(pond, 1, 0, true);
    }

    @Override
    public int places() {
        return StartGrid.PLACES;
    }

    PondSettings withNextLaps() {
        return new PondSettings(this.pond, this.laps % MAX_LAPS + 1, this.stake, this.isOpen);
    }

    PondSettings withNextStake() {
        return new PondSettings(this.pond, this.laps, RaceSettings.nextStake(this.stake), this.isOpen);
    }

    PondSettings withOpen(boolean open) {
        return new PondSettings(this.pond, this.laps, this.stake, open);
    }

    @Override
    public PondSettings withoutStake() {
        return new PondSettings(this.pond, this.laps, 0, this.isOpen);
    }
}
