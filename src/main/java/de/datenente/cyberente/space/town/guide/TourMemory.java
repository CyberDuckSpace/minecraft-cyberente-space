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

import de.datenente.cyberente.space.SpaceKeys;
import java.util.Optional;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;

/** Where the tour of a player goes on next time, saved with him. On his thread. */
final class TourMemory {

    private static final NamespacedKey NEXT = SpaceKeys.of("town_tour");

    /** Of who has seen everything. */
    private static final String DONE = "";

    private TourMemory() {}

    /** Whether he has been on a tour before. */
    static boolean knowsTour(Player player) {
        return player.getPersistentDataContainer().has(NEXT, PersistentDataType.STRING);
    }

    /** The stop he has not seen yet; empty without a tour that was broken off. */
    static Optional<TourStop> next(Player player) {
        return Optional.ofNullable(player.getPersistentDataContainer().get(NEXT, PersistentDataType.STRING))
                .flatMap(TourStop::at);
    }

    /** @param spot of the stop he is on the way to */
    static void setNext(Player player, String spot) {
        player.getPersistentDataContainer().set(NEXT, PersistentDataType.STRING, spot);
    }

    static void finish(Player player) {
        setNext(player, DONE);
    }
}
