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
package de.datenente.cyberente.space.missions.probe;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.missions.Assignment;
import de.datenente.cyberente.space.missions.gear.GearKeeper;
import de.datenente.cyberente.space.missions.site.Site;
import de.datenente.cyberente.space.missions.site.SiteBlocks;
import de.datenente.cyberente.space.missions.site.SiteTask;
import de.datenente.cyberente.space.sounds.SoundGroup;
import org.bukkit.Chunk;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;

/**
 * The probes of {@link ProbeTask}. A click on one gives the data, then the probe is gone; whoever loses the data finds it
 * there again.
 */
public final class ProbeAction implements SiteTask.Action {

    private final Messages messages;
    private final GearKeeper gear;

    public ProbeAction(Messages messages, GearKeeper gear) {
        this.messages = messages;
        this.gear = gear;
    }

    @Override
    public boolean isNeeded(Player player, Assignment assignment) {
        return assignment
                .item()
                .filter(data -> data.count(player.getInventory()) > 0)
                .isEmpty();
    }

    @Override
    public void use(Player player, Assignment assignment, Site site, Chunk chunk) {
        if (!this.gear.hand(player, assignment.item().orElseThrow().create(1))) return;
        this.messages.send(player, "mission.probe.found");
        SoundGroup.MISSIONS.play(
                player, player.getLocation(), Sound.BLOCK_BEACON_ACTIVATE, SoundCategory.BLOCKS, 0.8f, 1.6f);
        SiteBlocks.clear(site, chunk);
    }
}
