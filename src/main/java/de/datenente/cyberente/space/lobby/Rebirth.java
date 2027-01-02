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
package de.datenente.cyberente.space.lobby;

import de.datenente.cyberente.scheduler.TaskHandle;
import de.datenente.cyberente.scheduler.TaskScheduler;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

/**
 * The first moments of a new life in the {@link LobbyBay}: half blind in a closed machine full of sparks, then it opens and the
 * player falls out. The glass in front is only sent, so nothing stays behind and it also works on Bedrock.
 *
 * <p>On the player's thread.
 */
final class Rebirth {

    /** So long the machine works (ticks). */
    private static final int WORKS_TICKS = 50;

    private static final int STEP_TICKS = 5;
    private static final int STEPS = WORKS_TICKS / STEP_TICKS;

    /** The sight only comes back outside. */
    private static final int BLIND_TICKS = WORKS_TICKS + 25;

    /** Out of the chamber and over the edge. */
    private static final Vector PUSH = new Vector(0, 0.2, 0.45);

    /** Further away from his place he has left by himself (blocks). */
    private static final double LEFT = 1;

    /** A ring of sparks goes up around him. */
    private static final int SPARKS = 8;

    private static final double RING = 0.4;
    private static final double BODY = 1.8;

    private final TaskScheduler scheduler;

    Rebirth(TaskScheduler scheduler) {
        this.scheduler = scheduler;
    }

    /** For a player who has just come back. Elsewhere than in the bay nothing happens. */
    void start(Player player) {
        Location place = player.getLocation();
        if (player.getGameMode() == GameMode.SPECTATOR || !LobbyBay.isArrival(place)) return;
        player.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, BLIND_TICKS, 0, false, false, false));
        new Life(player, place).start();
    }

    /** One player in one machine. */
    private final class Life {

        private final Player player;
        private final Location place;

        /** In front of the chamber and what is really there; empty where the bay has no machines. */
        private final Map<Location, BlockData> door;

        private int step;

        private Life(Player player, Location place) {
            this.player = player;
            this.place = place;
            Block front = place.getBlock().getRelative(BlockFace.SOUTH);
            this.door = LobbyBay.isChamber(place)
                    ? IntStream.range(0, RevivalMachineBlueprint.HEIGHT)
                            .mapToObj(up -> front.getRelative(0, up, 0))
                            .collect(Collectors.toMap(Block::getLocation, Block::getBlockData))
                    : Map.of();
        }

        private void start() {
            Rebirth.this.scheduler.runOnTimer(this.player, this::step, null, 1, STEP_TICKS);
        }

        private void step(TaskHandle task) {
            boolean isThere = this.player.isOnline()
                    && !this.player.isDead()
                    && this.player.getWorld().equals(this.place.getWorld())
                    && this.player.getLocation().distance(this.place) <= LEFT;
            if (isThere && this.step < STEPS) {
                work();
                this.step++;
                return;
            }
            task.cancel();
            if (this.player.isOnline()) open(isThere);
        }

        /** Who can see him, and himself: somebody who is invisible stays so. */
        private Collection<Player> viewers() {
            List<Player> viewers = new ArrayList<>(this.player.getTrackedBy());
            viewers.add(this.player);
            return viewers;
        }

        private void work() {
            BlockData glass = Material.LIGHT_BLUE_STAINED_GLASS.createBlockData();
            float pitch = 0.6f + 1.2f * this.step / STEPS;
            double height = BODY * this.step / STEPS;
            for (Player viewer : viewers()) {
                // Again and again: his client may still be waiting for the world
                this.door.keySet().forEach(block -> viewer.sendBlockChange(block, glass));
                viewer.playSound(this.place, Sound.BLOCK_RESPAWN_ANCHOR_CHARGE, 0.5f, pitch);
                for (int spark = 0; spark < SPARKS; spark++) {
                    double angle = 2 * Math.PI * (spark + this.step / 2.0) / SPARKS;
                    Location at = this.place.clone().add(RING * Math.cos(angle), height, RING * Math.sin(angle));
                    viewer.spawnParticle(Particle.END_ROD, at, 1, 0, 0, 0, 0);
                }
                viewer.spawnParticle(Particle.HAPPY_VILLAGER, middle(), 4, 0.3, 0.6, 0.3, 0);
            }
        }

        private Location middle() {
            return this.place.clone().add(0, BODY / 2, 0);
        }

        private void open(boolean isThere) {
            for (Player viewer : viewers()) {
                if (viewer.getWorld().equals(this.place.getWorld())) {
                    this.door.forEach(viewer::sendBlockChange);
                }
                if (!isThere) continue;
                viewer.playSound(this.place, Sound.BLOCK_RESPAWN_ANCHOR_SET_SPAWN, 0.8f, 1.4f);
                viewer.spawnParticle(Particle.CLOUD, middle(), 25, 0.3, 0.6, 0.3, 0.08);
            }
            if (isThere && !this.door.isEmpty()) this.player.setVelocity(PUSH);
        }
    }
}
