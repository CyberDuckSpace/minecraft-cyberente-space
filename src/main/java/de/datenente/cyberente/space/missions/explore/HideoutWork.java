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

import de.datenente.cyberente.space.bases.OfficialBase;
import de.datenente.cyberente.space.missions.Assignment;
import de.datenente.cyberente.space.missions.FieldWork;
import de.datenente.cyberente.space.missions.Mission;
import de.datenente.cyberente.space.missions.MissionListener;
import de.datenente.cyberente.space.missions.combat.DefeatWork;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

/** The fight of a {@link HideoutTask}, and the base that is known after it. */
public final class HideoutWork implements FieldWork, MissionListener, Listener {

    private final DefeatWork fight;

    /** Where the players are fighting: when the stage is over nothing says it any more. */
    private final Map<UUID, Hideout> hideouts = new ConcurrentHashMap<>();

    private record Hideout(String mission, ExploreGoals goals, OfficialBase base) {}

    public HideoutWork(DefeatWork fight) {
        this.fight = fight;
    }

    @Override
    public void look(Player player, Assignment assignment) {
        if (!(assignment.mission().task() instanceof HideoutTask task)) return;
        task.base(assignment, player.getWorld())
                .ifPresent(base -> this.hideouts.put(
                        player.getUniqueId(), new Hideout(assignment.mission().id(), task.goals(), base)));
        this.fight.look(player, assignment);
    }

    @Override
    public void finished(UUID player, Mission mission, int stage) {
        Hideout hideout = this.hideouts.get(player);
        if (hideout == null || !hideout.mission().equals(mission.id())) return;
        this.hideouts.remove(player);
        hideout.goals().reveal(player, hideout.base());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        this.hideouts.remove(event.getPlayer().getUniqueId());
    }
}
