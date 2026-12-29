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
package de.datenente.cyberente.space.life;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

/**
 * Only so many creatures an hour leave something for a player: a farm does not pay off. Kept in memory, a restart forgets
 * it. From any thread.
 */
final class LootLimit {

    static final long HOUR_MILLIS = 60 * 60 * 1000L;

    private final int perHour;
    private final LongSupplier clock;
    private final Map<UUID, Deque<Long>> taken = new ConcurrentHashMap<>();

    /** @param clock in milliseconds */
    LootLimit(int perHour, LongSupplier clock) {
        this.perHour = perHour;
        this.clock = clock;
    }

    /** Takes one if there is one left. */
    boolean take(UUID player) {
        long now = this.clock.getAsLong();
        boolean[] isLeft = {false};
        this.taken.compute(player, (id, times) -> {
            Deque<Long> recent = times == null ? new ArrayDeque<>() : times;
            while (!recent.isEmpty() && now - recent.getFirst() >= HOUR_MILLIS) recent.removeFirst();
            isLeft[0] = recent.size() < this.perHour;
            if (isLeft[0]) recent.addLast(now);
            return recent;
        });
        return isLeft[0];
    }
}
