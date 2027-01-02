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
package de.datenente.cyberente.space.tutorial;

import de.datenente.cyberente.space.SpaceKeys;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;

/** Which stops a player has really been at, in all his tries, saved on him. Skipped ones are none of them. On his thread. */
final class SeenStops {

    private static final NamespacedKey SEEN = SpaceKeys.of("tutorial_seen");

    void add(Player player, TutorialStop stop) {
        List<String> seen = new ArrayList<>(ids(player));
        if (seen.contains(stop.id())) return;
        seen.add(stop.id());
        player.getPersistentDataContainer().set(SEEN, PersistentDataType.LIST.strings(), seen);
    }

    /** @param stops those there are at the moment: nobody has to wait for the others */
    List<TutorialStop> missing(Player player, List<TutorialStop> stops) {
        List<String> seen = ids(player);
        return stops.stream().filter(stop -> !seen.contains(stop.id())).toList();
    }

    private static List<String> ids(Player player) {
        return player.getPersistentDataContainer().getOrDefault(SEEN, PersistentDataType.LIST.strings(), List.of());
    }
}
