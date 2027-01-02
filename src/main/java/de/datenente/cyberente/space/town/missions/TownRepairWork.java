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
package de.datenente.cyberente.space.town.missions;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.features.CreativeFree;
import de.datenente.cyberente.space.missions.Assignment;
import de.datenente.cyberente.space.missions.FieldWork;
import de.datenente.cyberente.space.missions.MissionStage;
import de.datenente.cyberente.space.missions.Missions;
import java.util.List;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.PlayerInventory;

/** A right click on something broken repairs it, for the material. No block changes: it is only broken for those who repair it. */
final class TownRepairWork implements FieldWork, Listener {

    /** From here one sees the smoke (blocks). */
    private static final double SMOKING = 40;

    /** A clicked block this close to the spot belongs to it, whatever its height: a clock hangs high. */
    private static final double REACH = 5;

    /** Above the ground, where the smoke is. */
    private static final double SMOKE_HEIGHT = 1.5;

    private final TaskScheduler scheduler;
    private final Messages messages;
    private final Missions missions;
    private final CreativeFree free;

    TownRepairWork(TaskScheduler scheduler, Messages messages, Missions missions, CreativeFree free) {
        this.scheduler = scheduler;
        this.messages = messages;
        this.missions = missions;
        this.free = free;
    }

    @Override
    public void look(Player player, Assignment assignment) {
        assignment
                .place(player.getWorld())
                .filter(place -> FieldWork.isNear(player, place, SMOKING))
                .map(place -> place.add(0, SMOKE_HEIGHT, 0))
                .ifPresent(place -> {
                    player.spawnParticle(Particle.LARGE_SMOKE, place, 8, 0.8, 0.6, 0.8, 0.01);
                    player.spawnParticle(Particle.ELECTRIC_SPARK, place, 12, 1, 0.8, 1, 0.05);
                });
    }

    /** Before the protection of the town, which has nothing against it. */
    @EventHandler(priority = EventPriority.LOW)
    public void onClick(PlayerInteractEvent event) {
        Block block = event.getClickedBlock();
        if (block == null || !event.getAction().isRightClick()) return;
        Player player = event.getPlayer();
        Assignment assignment = this.missions.tracked(player.getUniqueId()).orElse(null);
        if (assignment == null || !(assignment.mission().task() instanceof TownRepairTask task) || !task.isOpen())
            return;
        Location place = assignment
                .place(block.getWorld())
                .filter(spot -> isPart(block, spot))
                .orElse(null);
        if (place == null) return;
        event.setCancelled(true);
        if (event.getHand() == EquipmentSlot.HAND) repair(player, task, assignment, place);
    }

    private static boolean isPart(Block block, Location spot) {
        return block.getWorld().equals(spot.getWorld())
                && Math.hypot(block.getX() - spot.getBlockX(), block.getZ() - spot.getBlockZ()) <= REACH;
    }

    private void repair(Player player, TownRepairTask task, Assignment assignment, Location place) {
        PlayerInventory inventory = player.getInventory();
        List<MissionStage.Reward> material = this.free.missions(player) ? List.of() : task.material();
        for (MissionStage.Reward kind : material) {
            int missing = kind.amount() - kind.item().count(inventory);
            if (missing <= 0) continue;
            this.messages.send(
                    player, "mission.repair.missing", missing, kind.item().name());
            return;
        }
        Location middle = place.clone().add(0, SMOKE_HEIGHT, 0);
        this.missions
                .handInStep(player, assignment, () -> MissionStage.Reward.take(inventory, material))
                .thenAccept(isCounted -> {
                    if (isCounted) this.scheduler.runAt(middle, () -> celebrate(middle));
                });
    }

    private static void celebrate(Location middle) {
        middle.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, middle, 24, 0.9, 0.9, 0.9);
        middle.getWorld().playSound(middle, Sound.BLOCK_ANVIL_USE, SoundCategory.BLOCKS, 0.7f, 1.3f);
    }
}
