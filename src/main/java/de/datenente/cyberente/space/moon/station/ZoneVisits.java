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
package de.datenente.cyberente.space.moon.station;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Who knows that they are in a protected zone, so each way in and out is told once. Between {@code inside} and
 * {@code close} nothing changes: whoever walks along the border hears nothing.
 */
final class ZoneVisits {

    enum Step {
        NONE,
        ENTERED,
        LEFT
    }

    /** The world of the zone they are in, by player. */
    private final Map<UUID, UUID> worlds = new ConcurrentHashMap<>();

    /**
     * On the thread of the player.
     *
     * @param inside whether they are in a zone
     * @param close whether they are in one or right next to it
     */
    Step move(UUID player, UUID world, boolean inside, boolean close) {
        UUID before = this.worlds.get(player);
        // Another world: they know that they are no longer there
        boolean known = world.equals(before);
        if (inside) {
            this.worlds.put(player, world);
            return known ? Step.NONE : Step.ENTERED;
        }
        if (known && close) return Step.NONE;
        this.worlds.remove(player);
        return known ? Step.LEFT : Step.NONE;
    }

    void forget(UUID player) {
        this.worlds.remove(player);
    }

    void clear() {
        this.worlds.clear();
    }
}
