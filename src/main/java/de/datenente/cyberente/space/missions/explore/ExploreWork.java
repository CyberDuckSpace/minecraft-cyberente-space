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
package de.datenente.cyberente.space.missions.explore;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.features.CreativeFree;
import de.datenente.cyberente.space.missions.Assignment;
import de.datenente.cyberente.space.missions.FieldWork;
import de.datenente.cyberente.space.missions.MissionCounter;
import de.datenente.cyberente.space.missions.MissionStage;
import java.util.List;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.inventory.PlayerInventory;

/** Counts as soon as the player comes to the base of an {@link ExploreTask}, with everything he has to bring. */
public final class ExploreWork implements FieldWork {

    private final Messages messages;
    private final MissionCounter counter;
    private final CreativeFree free;

    public ExploreWork(Messages messages, MissionCounter counter, CreativeFree free) {
        this.messages = messages;
        this.counter = counter;
        this.free = free;
    }

    @Override
    public void look(Player player, Assignment assignment) {
        if (player.isDead()
                || player.getGameMode() == GameMode.SPECTATOR
                || !(assignment.mission().task() instanceof ExploreTask task)) return;
        boolean isThere = task.base(assignment, player.getWorld())
                .filter(base -> task.goals().isIn(player, base))
                .isPresent();
        if (!isThere) return;
        List<MissionStage.Reward> items = this.free.missions(player) ? List.of() : task.items();
        PlayerInventory inventory = player.getInventory();
        for (MissionStage.Reward kind : items) {
            int missing = kind.amount() - kind.item().count(inventory);
            if (missing <= 0) continue;
            player.sendActionBar(this.messages.text(
                    "mission.repair.missing", missing, kind.item().name()));
            return;
        }
        if (items.isEmpty()) {
            this.counter.countStep(player, assignment, isCounted -> {});
        } else {
            this.counter.handInStep(
                    player, assignment, () -> MissionStage.Reward.take(inventory, items), isCounted -> {});
        }
    }
}
