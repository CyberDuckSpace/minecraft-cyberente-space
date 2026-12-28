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
import de.datenente.cyberente.space.missions.Assignment;
import de.datenente.cyberente.space.missions.FieldWork;
import de.datenente.cyberente.space.missions.MissionBoard;
import de.datenente.cyberente.space.missions.Planet;
import java.util.Map;
import java.util.Optional;
import org.bukkit.Chunk;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;

/** Players on their way to the site of a {@link SiteTask}, and their clicks on it. */
public final class SiteField implements FieldWork, Listener {

    private final Messages messages;
    private final MissionBoard board;
    private final Sites sites;
    private final Map<Class<? extends SiteTask>, SiteTask.Action> actions;

    public SiteField(
            Messages messages,
            MissionBoard board,
            Sites sites,
            Map<Class<? extends SiteTask>, SiteTask.Action> actions) {
        this.messages = messages;
        this.board = board;
        this.sites = sites;
        this.actions = Map.copyOf(actions);
    }

    private Optional<SiteTask.Action> action(Assignment assignment) {
        return Optional.ofNullable(this.actions.get(assignment.mission().task().getClass()));
    }

    @Override
    public void look(Player player, Assignment assignment) {
        if (!(assignment.mission().task() instanceof SiteTask task)) return;
        if (action(assignment)
                .filter(action -> action.isNeeded(player, assignment))
                .isEmpty()) return;
        assignment.place(player.getWorld()).ifPresent(place -> this.sites.show(player, place, task.site()));
    }

    // region Clicks
    @EventHandler(priority = EventPriority.LOW)
    public void onClick(PlayerInteractEvent event) {
        Block block = event.getClickedBlock();
        if (block == null || Planet.of(block.getWorld()).isEmpty()) return;
        SiteBlocks.at(block).ifPresent(site -> {
            event.setCancelled(true);
            if (event.getHand() == EquipmentSlot.HAND) click(event.getPlayer(), site, block.getChunk());
        });
    }

    private void click(Player player, Site site, Chunk chunk) {
        // The second click of an impatient player
        if (SiteBlocks.isFinished(site, chunk)) return;
        Assignment assignment = lookingFor(player, site, chunk).orElse(null);
        if (assignment != null) {
            action(assignment)
                    .filter(action -> action.isNeeded(player, assignment))
                    .ifPresent(action -> action.use(player, assignment, site, chunk));
        } else if (site.isForClicks()) {
            this.messages.send(player, "mission.site.foreign");
        }
    }

    /** The mission of this player that leads to this site. */
    private Optional<Assignment> lookingFor(Player player, Site site, Chunk chunk) {
        return this.board.assignments(player.getUniqueId()).stream()
                .filter(assignment -> assignment.mission().task() instanceof SiteTask task && task.site() == site)
                .filter(assignment -> assignment
                        .place(chunk.getWorld())
                        .filter(place -> place.getWorld().equals(chunk.getWorld()))
                        .filter(place ->
                                place.getBlockX() >> 4 == chunk.getX() && place.getBlockZ() >> 4 == chunk.getZ())
                        .isPresent())
                .findFirst();
    }
    // endregion
}
