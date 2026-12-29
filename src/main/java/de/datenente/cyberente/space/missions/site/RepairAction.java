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
package de.datenente.cyberente.space.missions.site;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.missions.Assignment;
import de.datenente.cyberente.space.missions.MissionCounter;
import de.datenente.cyberente.space.missions.MissionStage;
import de.datenente.cyberente.space.waiting.WaitingItems;
import java.util.List;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.inventory.PlayerInventory;

/**
 * Repairs what a player clicks on, if they have all the material with them. The material leaves the inventory first and
 * comes back if the work could not be counted.
 */
public final class RepairAction implements SiteTask.Action {

    private final TaskScheduler scheduler;
    private final Messages messages;
    private final MissionCounter counter;
    private final Sites sites;

    public RepairAction(TaskScheduler scheduler, Messages messages, MissionCounter counter, Sites sites) {
        this.scheduler = scheduler;
        this.messages = messages;
        this.counter = counter;
        this.sites = sites;
    }

    @Override
    public boolean isNeeded(Player player, Assignment assignment) {
        return true;
    }

    @Override
    public void use(Player player, Assignment assignment, Site site, Chunk chunk) {
        List<MissionStage.Reward> material = ((RepairTask) assignment.mission().task()).material();
        PlayerInventory inventory = player.getInventory();
        for (MissionStage.Reward kind : material) {
            int missing = kind.amount() - kind.item().count(inventory);
            if (missing <= 0) continue;
            this.messages.send(
                    player, "mission.repair.missing", missing, kind.item().name());
            return;
        }
        Location place = SiteBlocks.find(site, chunk).orElseThrow().getLocation();
        material.forEach(kind -> kind.item().take(inventory, kind.amount()));
        Runnable giveBack =
                () -> material.forEach(kind -> player.give(kind.item().stacks(kind.amount())));
        boolean counting = this.counter.countStep(player, assignment, saved -> {
            if (saved) {
                this.sites.finish(site, place);
                // It is counted, a crash must not bring the material back
                this.scheduler.runOn(player, () -> WaitingItems.save(player), null);
            } else {
                this.scheduler.runOn(player, giveBack, null);
            }
        });
        if (!counting) giveBack.run();
    }
}
