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

import de.datenente.cyberente.space.moon.station.StationZone.Station;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** Which guards are out: not too many for a station and only one for a monster. From any thread. */
final class GuardRoster {

    static final int PER_STATION = 4;

    /** Of one guard, from the ground and back. */
    static final class Duty {

        private final Station station;
        private @Nullable UUID monster;

        private Duty(Station station, UUID monster) {
            this.station = station;
            this.monster = monster;
        }
    }

    private final Set<Duty> duties = new HashSet<>();

    /** Whether another guard may come for this monster. */
    synchronized boolean isNeeded(Station station, UUID monster) {
        return !isTaken(monster) && count(station) < PER_STATION;
    }

    /** Empty if there are enough. */
    synchronized Optional<Duty> send(Station station, UUID monster) {
        if (!isNeeded(station, monster)) return Optional.empty();
        Duty duty = new Duty(station, monster);
        this.duties.add(duty);
        return Optional.of(duty);
    }

    /** A guard that is already there takes the next one. @return false if somebody else has it */
    synchronized boolean take(Duty duty, UUID monster) {
        if (!this.duties.contains(duty) || isTaken(monster)) return false;
        duty.monster = monster;
        return true;
    }

    /** Its monster is dead, gone or out of sight. */
    synchronized void rest(Duty duty) {
        duty.monster = null;
    }

    synchronized void dismiss(Duty duty) {
        this.duties.remove(duty);
    }

    private boolean isTaken(UUID monster) {
        return this.duties.stream().anyMatch(duty -> monster.equals(duty.monster));
    }

    private long count(Station station) {
        return this.duties.stream().filter(duty -> duty.station.equals(station)).count();
    }
}
