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
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/** Something a round can be about. A game adds one class for each of its goals; {@link Rounds} does all the rest. */
public interface RoundGoal {

    /**
     * What players see of it.
     *
     * @param nameKey key of a message, in a few words
     * @param hintKey key of a message: how to win
     * @param hands what they play with
     * @param minutes after that the round is over in any case
     */
    record About(String nameKey, String hintKey, Material icon, RoundRule rule, RoundHands hands, int minutes) {}

    About about();

    /**
     * Chooses what has to be done this time. Nobody has started yet.
     *
     * @param players all of them are in the world of the game
     * @param score gets what they do from now on
     * @return ends on any thread
     */
    CompletableFuture<RoundTask> begin(List<Player> players, RoundScore score);

    static List<UUID> ids(Collection<Player> players) {
        return players.stream().map(Player::getUniqueId).toList();
    }
}
