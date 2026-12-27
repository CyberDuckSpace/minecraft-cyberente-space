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
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.missions.Assignment;
import de.datenente.cyberente.space.missions.FieldWork;
import de.datenente.cyberente.space.missions.MissionBoard;
import de.datenente.cyberente.space.missions.MissionItem;
import de.datenente.cyberente.space.moon.MoonRules;
import java.util.Optional;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;

/**
 * The probes of {@link ProbeTask}. A probe stands at its place as soon as its player comes close, so this also works in
 * worlds that were explored long ago. A click on it gives the data, then the probe is gone; whoever loses the data
 * finds it there again.
 */
public final class ProbeSearch implements FieldWork, Listener {

    /** The probe appears when the player is this close. */
    private static final double SIGHT = 64;

    /** A column of light above the probe, for everybody in sight. */
    private static final int BEAM_FROM = 3;

    private static final int BEAM_TO = 24;

    private final TaskScheduler scheduler;
    private final Messages messages;
    private final MissionBoard board;

    public ProbeSearch(TaskScheduler scheduler, Messages messages, MissionBoard board) {
        this.scheduler = scheduler;
        this.messages = messages;
        this.board = board;
    }

    @Override
    public void look(Player player, Assignment assignment) {
        if (!MoonRules.isMoon(player.getWorld()) || carriesData(player, assignment)) return;
        assignment
                .place(player.getWorld())
                .filter(place -> FieldWork.isNear(player, place, SIGHT))
                .ifPresent(place -> this.scheduler.runAt(place, () -> {
                    if (place.isChunkLoaded()) signal(ProbeWreck.raise(place));
                }));
    }

    private static boolean carriesData(Player player, Assignment assignment) {
        return assignment
                .item()
                .filter(data -> data.count(player.getInventory()) > 0)
                .isPresent();
    }

    private static void signal(Block probe) {
        World world = probe.getWorld();
        Location middle = probe.getLocation().toCenterLocation();
        for (int height = BEAM_FROM; height <= BEAM_TO; height++) {
            world.spawnParticle(Particle.END_ROD, middle.clone().add(0, height, 0), 1, 0.05, 0.3, 0.05, 0, null, true);
        }
        world.playSound(middle, Sound.BLOCK_NOTE_BLOCK_BIT, SoundCategory.BLOCKS, 2f, 1.8f);
    }

    // region Clicks
    @EventHandler(priority = EventPriority.LOW)
    public void onClick(PlayerInteractEvent event) {
        Block block = event.getClickedBlock();
        if (block == null || !MoonRules.isMoon(block.getWorld()) || !ProbeWreck.isPart(block)) return;
        event.setCancelled(true);
        if (event.getHand() == EquipmentSlot.HAND) open(event.getPlayer(), block.getChunk());
    }

    @EventHandler(ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Block block = event.getBlock();
        if (MoonRules.isMoon(block.getWorld()) && ProbeWreck.isPart(block)) event.setCancelled(true);
    }

    private void open(Player player, Chunk chunk) {
        Assignment assignment = lookingFor(player, chunk).orElse(null);
        if (assignment == null) {
            this.messages.send(player, "mission.probe.foreign");
            return;
        }
        if (carriesData(player, assignment)) return;
        MissionItem data = assignment.item().orElseThrow();
        // What does not fit is dropped
        player.give(data.create(1));
        this.messages.send(player, "mission.probe.found");
        player.playSound(player.getLocation(), Sound.BLOCK_BEACON_ACTIVATE, SoundCategory.BLOCKS, 0.8f, 1.6f);
        ProbeWreck.clear(chunk);
    }

    /** The mission of this player that leads to this chunk. */
    private Optional<Assignment> lookingFor(Player player, Chunk chunk) {
        return this.board.assignments(player.getUniqueId()).stream()
                .filter(assignment -> assignment.mission().task() instanceof ProbeTask)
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
