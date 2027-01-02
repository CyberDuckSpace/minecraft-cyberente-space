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
package de.datenente.cyberente.space.town.clicker;

import de.datenente.cyberente.space.SpaceKeys;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;

/** How many biscuits a player has got from the {@link QuackClicker}: only a number, saved with him. On his thread. */
final class ClickerScore {

    private static final NamespacedKey BISCUITS = SpaceKeys.of("quack_clicker");

    /** After so many there is something to hear. */
    private static final int PARTY_EVERY = 100;

    private ClickerScore() {}

    static long of(Player player) {
        return player.getPersistentDataContainer().getOrDefault(BISCUITS, PersistentDataType.LONG, 0L);
    }

    /** @return the new number */
    static long add(Player player) {
        long biscuits = of(player) + 1;
        player.getPersistentDataContainer().set(BISCUITS, PersistentDataType.LONG, biscuits);
        return biscuits;
    }

    static boolean isParty(long biscuits) {
        return biscuits % PARTY_EVERY == 0;
    }
}
