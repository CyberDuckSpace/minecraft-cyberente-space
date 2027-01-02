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
import de.datenente.cyberente.space.compass.Arrow;
import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.rounds.RoundGoal;
import de.datenente.cyberente.space.rounds.RoundHands;
import de.datenente.cyberente.space.rounds.RoundRule;
import de.datenente.cyberente.space.rounds.RoundScore;
import de.datenente.cyberente.space.rounds.RoundTask;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ThreadLocalRandom;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/** Who stands on one of the islands far away first; everybody begins on the start island. */
final class IslandGoal implements RoundGoal {

    private static final About ABOUT = new About(
            "lucky.round.island", "lucky.round.island-hint", Material.SPYGLASS, RoundRule.FIRST, RoundHands.OWN, 15);

    /** Above its surface, up to the top of a tree. */
    private static final int ABOVE = 8;

    /** Below its surface, if somebody has dug there. */
    private static final int BELOW = 2;

    private final Messages messages;

    IslandGoal(Messages messages) {
        this.messages = messages;
    }

    @Override
    public About about() {
        return ABOUT;
    }

    @Override
    public CompletableFuture<RoundTask> begin(List<Player> players, RoundScore score) {
        IslandPlan plan = new IslandPlan(players.getFirst().getWorld().getSeed());
        Island target = plan.target(ThreadLocalRandom.current());
        return CompletableFuture.completedFuture(new Way(this.messages, target, score));
    }

    /** To one island. */
    private record Way(Messages messages, Island target, RoundScore score) implements RoundTask {

        @Override
        public Component text() {
            BlockPos top = this.target.top();
            return this.messages.text("lucky.round.island-task", top.x(), top.z());
        }

        @Override
        public Component look(Player player) {
            Location place = player.getLocation();
            if (isOn(this.target, place)) this.score.done(player.getUniqueId());
            double x = this.target.top().x() + 0.5 - place.getX();
            double z = this.target.top().z() + 0.5 - place.getZ();
            return this.messages.text(
                    "lucky.round.island-bar", String.valueOf(Arrow.to(place, x, z)), Math.round(Math.hypot(x, z)));
        }
    }

    static boolean isOn(Island island, Location place) {
        BlockPos top = island.top();
        double distance = Math.hypot(top.x() + 0.5 - place.getX(), top.z() + 0.5 - place.getZ());
        double height = place.getY() - top.y() - 1;
        return distance <= island.radius() + 0.5 && height >= -BELOW && height <= ABOVE;
    }
}
