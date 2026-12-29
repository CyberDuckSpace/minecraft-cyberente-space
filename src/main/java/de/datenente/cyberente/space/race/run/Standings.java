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
package de.datenente.cyberente.space.race.run;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Who is where in a race. The drivers tell it from their threads. */
final class Standings {

    /** @param ticks the whole time */
    record Finish(UUID player, double ticks) {}

    /** Those who still drive, by {@link RaceProgress#score}. */
    private final Map<UUID, Double> scores = new HashMap<>();

    private final List<Finish> finished = new ArrayList<>();

    Standings(Collection<UUID> drivers) {
        drivers.forEach(driver -> this.scores.put(driver, 0.0));
    }

    synchronized void update(UUID player, double score) {
        this.scores.computeIfPresent(player, (driver, old) -> score);
    }

    /** From 1; those who are at the finish are before all others. */
    synchronized int place(UUID player) {
        Double own = this.scores.get(player);
        if (own == null) return finishPlace(player);
        long before = this.scores.values().stream().filter(score -> score > own).count();
        return (int) before + this.finished.size() + 1;
    }

    private int finishPlace(UUID player) {
        for (int index = 0; index < this.finished.size(); index++) {
            if (this.finished.get(index).player().equals(player)) return index + 1;
        }
        return this.finished.size() + this.scores.size() + 1;
    }

    /** Who needed less time is before others who were told earlier. Nothing happens for somebody who is out. */
    synchronized void finish(UUID player, double ticks) {
        if (this.scores.remove(player) == null) return;
        this.finished.add(new Finish(player, ticks));
        this.finished.sort(Comparator.comparingDouble(Finish::ticks));
    }

    /** They have given up, or drive no longer. */
    synchronized void remove(UUID player) {
        this.scores.remove(player);
    }

    synchronized List<Finish> finished() {
        return List.copyOf(this.finished);
    }

    /** Whether nobody drives any more. */
    synchronized boolean isOver() {
        return this.scores.isEmpty();
    }

    synchronized int count() {
        return this.scores.size() + this.finished.size();
    }
}
