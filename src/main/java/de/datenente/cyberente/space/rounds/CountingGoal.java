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

import de.datenente.cyberente.messages.Messages;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiFunction;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

/** A goal that is the same each time: something in the game counts for the players. */
public final class CountingGoal implements RoundGoal {

    private final Messages messages;
    private final About about;
    private final BiFunction<RoundScore, UUID, Component> status;
    private final RoundPlayers<RoundScore> players = new RoundPlayers<>();

    /** @param status how far a player is, for his bar */
    public CountingGoal(Messages messages, About about, BiFunction<RoundScore, UUID, Component> status) {
        this.messages = messages;
        this.about = about;
        this.status = status;
    }

    @Override
    public About about() {
        return this.about;
    }

    /** For what a player has just done; empty if he plays for something else. From any thread. */
    public Optional<RoundScore> score(Player player) {
        return this.players.of(player.getUniqueId());
    }

    @Override
    public CompletableFuture<RoundTask> begin(List<Player> all, RoundScore score) {
        this.players.add(RoundGoal.ids(all), score);
        return CompletableFuture.completedFuture(new RoundTask() {
            @Override
            public Component text() {
                return CountingGoal.this.messages.text(CountingGoal.this.about.hintKey());
            }

            @Override
            public Component look(Player player) {
                return CountingGoal.this.status.apply(score, player.getUniqueId());
            }

            @Override
            public void end() {
                CountingGoal.this.players.remove(score);
            }
        });
    }
}
