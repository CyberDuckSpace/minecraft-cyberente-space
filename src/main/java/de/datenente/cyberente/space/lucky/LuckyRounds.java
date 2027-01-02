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
package de.datenente.cyberente.space.lucky;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.rounds.CountingGoal;
import de.datenente.cyberente.space.rounds.RoundGoal;
import de.datenente.cyberente.space.rounds.RoundHands;
import de.datenente.cyberente.space.rounds.RoundRule;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/** What rounds on the islands can be about, and what counts for them. */
final class LuckyRounds {

    private final RoundGoal island;
    private final CountingGoal survivor;
    private final CountingGoal blocks;

    LuckyRounds(Messages messages) {
        this.island = new IslandGoal(messages);
        this.survivor = new CountingGoal(
                messages,
                new RoundGoal.About(
                        "lucky.round.survivor",
                        "lucky.round.survivor-hint",
                        Material.TOTEM_OF_UNDYING,
                        RoundRule.LAST,
                        RoundHands.EMPTY,
                        15),
                (score, player) -> messages.text("lucky.round.survivor-bar", score.left()));
        this.blocks = new CountingGoal(
                messages,
                new RoundGoal.About(
                        "lucky.round.blocks",
                        "lucky.round.blocks-hint",
                        Material.GOLD_BLOCK,
                        RoundRule.MOST,
                        RoundHands.OWN,
                        10),
                (score, player) -> messages.text("lucky.round.blocks-bar", score.points(player)));
    }

    List<RoundGoal> goals() {
        return List.of(this.island, this.survivor, this.blocks);
    }

    /** A Lucky Block. */
    void opened(Player player) {
        this.blocks.score(player).ifPresent(score -> score.point(player.getUniqueId()));
    }

    /** Fallen or dead. */
    void lost(Player player) {
        this.survivor.score(player).ifPresent(score -> score.out(player.getUniqueId()));
    }
}
