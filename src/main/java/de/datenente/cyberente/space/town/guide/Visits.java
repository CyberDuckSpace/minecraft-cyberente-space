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
package de.datenente.cyberente.space.town.guide;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/** Who is visiting the town. Someone who only looks out for a moment is still on the same visit. From any thread. */
final class Visits {

    private static final long PAUSE_NANOS = TimeUnit.MINUTES.toNanos(5);

    /** When each was last seen in the town. */
    private final Map<UUID, Long> seen = new ConcurrentHashMap<>();

    /**
     * Somebody is in the town.
     *
     * @param now of {@link System#nanoTime}
     * @return whether a new visit begins
     */
    boolean arrives(UUID player, long now) {
        Long before = this.seen.put(player, now);
        return before == null || now - before > PAUSE_NANOS;
    }

    void forget(UUID player) {
        this.seen.remove(player);
    }

    void clear() {
        this.seen.clear();
    }
}
