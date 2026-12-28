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

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * The mission of the day a player has at a leader. It is chosen at the first visit of the day and stays the same until
 * midnight, whatever is unlocked meanwhile.
 *
 * @param taken whether it was accepted: it only counts once
 */
public record DailyMission(LocalDate day, String mission, boolean taken) {

    /** It brings this many times the coins. */
    static final int COIN_FACTOR = 2;

    /**
     * Another one for each player, leader and day; empty if there is nothing to choose from.
     *
     * @param unlocked in the order of {@code missions.json}
     */
    static Optional<DailyMission> choose(List<Mission> unlocked, UUID player, Leader leader, LocalDate day) {
        if (unlocked.isEmpty()) return Optional.empty();
        String seed = player + "/" + leader.id() + "/" + day;
        long mixed =
                UUID.nameUUIDFromBytes(seed.getBytes(StandardCharsets.UTF_8)).getMostSignificantBits();
        Mission chosen = unlocked.get(Math.floorMod(mixed, unlocked.size()));
        return Optional.of(new DailyMission(day, chosen.id(), false));
    }

    /** Whether this mission would count as the daily one if it was accepted now. */
    boolean isOpen(Mission mission) {
        return !this.taken && this.mission.equals(mission.id());
    }

    /** It was given up: the player can still do it today. */
    DailyMission asOpen() {
        return new DailyMission(this.day, this.mission, false);
    }

    DailyMission asTaken() {
        return new DailyMission(this.day, this.mission, true);
    }
}
