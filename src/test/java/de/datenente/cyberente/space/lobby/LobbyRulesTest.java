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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.scheduler.TaskHandle;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.build.BuildMode;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Zombie;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockIgniteEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.CreatureSpawnEvent.SpawnReason;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class LobbyRulesTest {

    final World lobby = mock(World.class);
    final World other = mock(World.class);
    final TaskScheduler scheduler = mock(TaskScheduler.class);
    final BuildMode buildMode = mock(BuildMode.class);
    boolean enabled = true;
    final LobbyRules rules = new LobbyRules(this.scheduler, this.buildMode, () -> this.enabled);

    @BeforeEach
    void worlds() {
        when(this.lobby.getGenerator()).thenReturn(new LobbyGenerator(block -> null));
        // Tasks run at once
        when(this.scheduler.runGlobal(any())).thenAnswer(call -> {
            call.<Runnable>getArgument(0).run();
            return mock(TaskHandle.class);
        });
        when(this.scheduler.runOn(any(), any(), any())).thenAnswer(call -> {
            call.<Runnable>getArgument(1).run();
            return mock(TaskHandle.class);
        });
    }

    Player player(World world, boolean builder) {
        Player player = mock(Player.class);
        when(player.getWorld()).thenReturn(world);
        when(player.getUniqueId()).thenReturn(UUID.randomUUID());
        when(this.buildMode.isOn(player)).thenReturn(builder);
        return player;
    }

    BlockBreakEvent breaking(World world, boolean builder) {
        BlockBreakEvent event = mock(BlockBreakEvent.class);
        Block block = mock(Block.class);
        when(block.getWorld()).thenReturn(world);
        when(event.getBlock()).thenReturn(block);
        Player player = player(world, builder);
        when(event.getPlayer()).thenReturn(player);
        return event;
    }

    EntityDamageEvent damage(Entity entity, DamageCause cause) {
        EntityDamageEvent event = mock(EntityDamageEvent.class);
        when(event.getEntity()).thenReturn(entity);
        when(event.getCause()).thenReturn(cause);
        return event;
    }

    PlayerMoveEvent move(Player player, double y) {
        PlayerMoveEvent event = mock(PlayerMoveEvent.class);
        when(event.getPlayer()).thenReturn(player);
        Location to = new Location(player.getWorld(), 60, y, 3);
        when(event.getTo()).thenReturn(to);
        return event;
    }

    @Test
    void onlyBuildersBreakAndPlaceBlocks() {
        BlockBreakEvent guest = breaking(this.lobby, false);
        this.rules.onBreak(guest);
        verify(guest).setCancelled(true);

        BlockBreakEvent builder = breaking(this.lobby, true);
        this.rules.onBreak(builder);
        verify(builder, never()).setCancelled(true);

        BlockPlaceEvent placed = mock(BlockPlaceEvent.class);
        Block block = mock(Block.class);
        when(block.getWorld()).thenReturn(this.lobby);
        when(placed.getBlock()).thenReturn(block);
        Player player = player(this.lobby, false);
        when(placed.getPlayer()).thenReturn(player);
        this.rules.onPlace(placed);
        verify(placed).setCancelled(true);
    }

    @Test
    void otherWorldsAndASwitchedOffLobbyAreLeftAlone() {
        BlockBreakEvent elsewhere = breaking(this.other, false);
        this.rules.onBreak(elsewhere);
        verify(elsewhere, never()).setCancelled(true);

        this.enabled = false;
        BlockBreakEvent off = breaking(this.lobby, false);
        this.rules.onBreak(off);
        verify(off, never()).setCancelled(true);
        Player player = player(this.lobby, false);
        EntityDamageEvent fall = damage(player, DamageCause.FALL);
        this.rules.onDamage(fall);
        verify(fall, never()).setCancelled(true);
    }

    @Test
    void playersAreNotHurtButCanBeKilledByCommand() {
        Player player = player(this.lobby, false);
        EntityDamageEvent fall = damage(player, DamageCause.FALL);
        this.rules.onDamage(fall);
        verify(fall).setCancelled(true);
        verify(player, never()).teleportAsync(any());

        EntityDamageEvent kill = damage(player, DamageCause.KILL);
        this.rules.onDamage(kill);
        verify(kill, never()).setCancelled(true);
    }

    @Test
    void mobsAreSafeFromGuestsButNotFromBuildersOrTheVoid() {
        Zombie mob = mock(Zombie.class);
        when(mob.getWorld()).thenReturn(this.lobby);

        EntityDamageByEntityEvent guest = mock(EntityDamageByEntityEvent.class);
        when(guest.getEntity()).thenReturn(mob);
        when(guest.getCause()).thenReturn(DamageCause.ENTITY_ATTACK);
        Player attacker = player(this.lobby, false);
        when(guest.getDamager()).thenReturn(attacker);
        this.rules.onDamage(guest);
        verify(guest).setCancelled(true);

        EntityDamageByEntityEvent builder = mock(EntityDamageByEntityEvent.class);
        when(builder.getEntity()).thenReturn(mob);
        when(builder.getCause()).thenReturn(DamageCause.ENTITY_ATTACK);
        Player owner = player(this.lobby, true);
        when(builder.getDamager()).thenReturn(owner);
        this.rules.onDamage(builder);
        verify(builder, never()).setCancelled(true);

        EntityDamageEvent falling = damage(mob, DamageCause.VOID);
        this.rules.onDamage(falling);
        verify(falling, never()).setCancelled(true);
    }

    @Test
    void nobodyGetsHungryButEatingWorks() {
        Player player = player(this.lobby, false);
        when(player.getFoodLevel()).thenReturn(10);
        FoodLevelChangeEvent hungry = mock(FoodLevelChangeEvent.class);
        when(hungry.getEntity()).thenReturn(player);
        when(hungry.getFoodLevel()).thenReturn(9);
        this.rules.onHunger(hungry);
        verify(hungry).setCancelled(true);

        FoodLevelChangeEvent eating = mock(FoodLevelChangeEvent.class);
        when(eating.getEntity()).thenReturn(player);
        when(eating.getFoodLevel()).thenReturn(14);
        this.rules.onHunger(eating);
        verify(eating, never()).setCancelled(true);
    }

    @Test
    void whoFallsOffComesBackToTheSpawnOnce() {
        Player player = player(this.lobby, false);
        when(this.lobby.getSpawnLocation()).thenReturn(new Location(this.lobby, 0, 101, 0));
        CompletableFuture<Boolean> teleport = new CompletableFuture<>();
        when(player.teleportAsync(any())).thenReturn(teleport);

        this.rules.onMove(move(player, LobbyRules.RESCUE_Y));
        verify(player, never()).teleportAsync(any());

        this.rules.onMove(move(player, LobbyRules.RESCUE_Y - 0.5));
        this.rules.onMove(move(player, LobbyRules.RESCUE_Y - 3));
        this.rules.onDamage(damage(player, DamageCause.VOID));
        ArgumentCaptor<Location> target = ArgumentCaptor.forClass(Location.class);
        verify(player, times(1)).teleportAsync(target.capture());
        assertEquals(new Location(this.lobby, 0.5, 101, 0.5), target.getValue());
        verify(player).setFallDistance(0);

        // Arrived: the next fall counts again
        teleport.complete(true);
        this.rules.onMove(move(player, LobbyRules.RESCUE_Y - 1));
        verify(player, times(2)).teleportAsync(any());
    }

    @Test
    void flyingAndOtherWorldsAreNoFall() {
        Player flying = player(this.lobby, true);
        when(flying.isFlying()).thenReturn(true);
        this.rules.onMove(move(flying, 0));
        verify(flying, never()).teleportAsync(any());

        Player miner = player(this.other, false);
        this.rules.onMove(move(miner, 0));
        verify(miner, never()).teleportAsync(any());
    }

    @Test
    void noFireNoExplosionsAndNoMobsOfTheGame() {
        BlockIgniteEvent fire = mock(BlockIgniteEvent.class);
        Block block = mock(Block.class);
        when(block.getWorld()).thenReturn(this.lobby);
        when(fire.getBlock()).thenReturn(block);
        this.rules.onIgnite(fire);
        verify(fire).setCancelled(true);

        EntityExplodeEvent explosion = mock(EntityExplodeEvent.class);
        when(explosion.getLocation()).thenReturn(new Location(this.lobby, 0, 100, 0));
        this.rules.onEntityExplode(explosion);
        verify(explosion).setCancelled(true);

        Zombie mob = mock(Zombie.class);
        when(mob.getWorld()).thenReturn(this.lobby);
        CreatureSpawnEvent natural = mock(CreatureSpawnEvent.class);
        when(natural.getEntity()).thenReturn(mob);
        when(natural.getSpawnReason()).thenReturn(SpawnReason.NATURAL);
        this.rules.onSpawn(natural);
        verify(natural).setCancelled(true);

        CreatureSpawnEvent npc = mock(CreatureSpawnEvent.class);
        when(npc.getEntity()).thenReturn(mob);
        when(npc.getSpawnReason()).thenReturn(SpawnReason.CUSTOM);
        this.rules.onSpawn(npc);
        verify(npc, never()).setCancelled(true);
    }

    /** The game reports both as a mount; a cancelled horse of a player would be lost. */
    @Test
    void theHorseOfAJoiningPlayerStaysButNoNewMounts() {
        for (int age : new int[] {0, 200}) {
            Zombie mount = mock(Zombie.class);
            when(mount.getWorld()).thenReturn(this.lobby);
            when(mount.getTicksLived()).thenReturn(age);
            CreatureSpawnEvent event = mock(CreatureSpawnEvent.class);
            when(event.getEntity()).thenReturn(mount);
            when(event.getSpawnReason()).thenReturn(SpawnReason.MOUNT);
            this.rules.onSpawn(event);
            verify(event, times(age == 0 ? 1 : 0)).setCancelled(true);
        }
    }
}
