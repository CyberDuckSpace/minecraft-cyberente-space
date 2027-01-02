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
package de.datenente.cyberente.space.vehicles.engine;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import org.bukkit.entity.Player;

/** A player hears only the engines closest to them, so a race does not get loud. On any thread. */
final class NearestEngines {

    static final int MAX_ENGINES = 3;

    /** Longer than any engine waits for its next sound. */
    static final long FORGET_MILLIS = 2500;

    private record Heard(double distance, long until) {}

    private final Map<Player, Map<UUID, Heard>> engines = new WeakHashMap<>();

    /**
     * An engine wants to be heard.
     *
     * @param driver whose engine it is
     * @return whether it is one of the closest
     */
    synchronized boolean isAmong(Player listener, UUID driver, double distance, long now) {
        Map<UUID, Heard> around = this.engines.computeIfAbsent(listener, player -> new HashMap<>());
        around.values().removeIf(heard -> heard.until() <= now);
        around.put(driver, new Heard(distance, now + FORGET_MILLIS));
        long closer = around.values().stream()
                .filter(heard -> heard.distance() < distance)
                .count();
        return closer < MAX_ENGINES;
    }
}
