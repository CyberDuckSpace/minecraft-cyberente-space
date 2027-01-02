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
package de.datenente.cyberente.space.rounds;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * What the players of one round have done, and who has won by its {@link RoundRule}. Players do something on threads of their own; it
 * is looked at once a second, and until then it does not count who was a moment faster. From any thread.
 */
public final class RoundScore {

    private final RoundRule rule;

    /** Who can still win, with their points, in the order in which they came. */
    private final Map<UUID, Integer> points = new LinkedHashMap<>();

    /** Who has done it, or is out, since the last look. */
    private final Set<UUID> recent = new LinkedHashSet<>();

    /** Nothing counts before the start. */
    private boolean isRunning;

    RoundScore(RoundRule rule, Collection<UUID> players) {
        this.rule = rule;
        players.forEach(player -> this.points.put(player, 0));
    }

    synchronized void start() {
        this.isRunning = true;
    }

    // region What players do
    /** One more for {@link RoundRule#MOST}. */
    public synchronized void point(UUID player) {
        if (this.isRunning) this.points.computeIfPresent(player, (id, before) -> before + 1);
    }

    /** They have done what had to be done, for {@link RoundRule#FIRST}. */
    public synchronized void done(UUID player) {
        if (this.isRunning && this.points.containsKey(player)) this.recent.add(player);
    }

    /** They have lost, for {@link RoundRule#LAST}. */
    public synchronized void out(UUID player) {
        if (this.isRunning && this.points.remove(player) != null) this.recent.add(player);
    }

    /** They do not want to play any more, so they do not win anything either. */
    synchronized void leave(UUID player) {
        this.points.remove(player);
        this.recent.remove(player);
    }
    // endregion

    public synchronized int points(UUID player) {
        return this.points.getOrDefault(player, 0);
    }

    synchronized boolean canWin(UUID player) {
        return this.points.containsKey(player);
    }

    /** How many can still win. */
    public synchronized int left() {
        return this.points.size();
    }

    /** Once a second. Empty while the round goes on; nobody has won if the list is empty. */
    synchronized Optional<List<UUID>> decide() {
        boolean isDone = this.rule == RoundRule.FIRST && !this.recent.isEmpty();
        if (isDone || this.points.isEmpty()) return Optional.of(List.copyOf(this.recent));
        if (this.points.size() == 1) return Optional.of(List.copyOf(this.points.keySet()));
        this.recent.clear();
        return Optional.empty();
    }

    /** The time is over. Without a single point nobody has won. */
    synchronized List<UUID> atTheEnd() {
        return switch (this.rule) {
            case FIRST -> List.of();
            case LAST -> List.copyOf(this.points.keySet());
            case MOST -> {
                int most = this.points.values().stream()
                        .mapToInt(Integer::intValue)
                        .max()
                        .orElse(0);
                yield this.points.entrySet().stream()
                        .filter(entry -> most > 0 && entry.getValue() == most)
                        .map(Map.Entry::getKey)
                        .toList();
            }
        };
    }
}
