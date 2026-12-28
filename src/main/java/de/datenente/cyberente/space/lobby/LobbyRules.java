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

import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.build.BuildMode;
import java.util.EnumSet;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockBurnEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockIgniteEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.CreatureSpawnEvent.SpawnReason;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.hanging.HangingBreakByEntityEvent;
import org.bukkit.event.hanging.HangingPlaceEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerBucketFillEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.jspecify.annotations.Nullable;

/**
 * Keeps lobby worlds as they are: nobody gets hurt or hungry, nothing is built, broken, blown up or burnt, no mobs
 * come on their own, and who falls off is brought back to the spawn. Only {@link BuildMode} lets admins build.
 */
public final class LobbyRules implements Listener {

    /** Below this height a falling player is brought back, long before the void would hurt. */
    static final int RESCUE_Y = LobbyGenerator.FLOOR_Y - 24;

    /** Mobs the game spawns on its own, and what comes with them. */
    private static final Set<SpawnReason> OWN_SPAWNS = EnumSet.of(
            SpawnReason.NATURAL,
            SpawnReason.JOCKEY,
            SpawnReason.MOUNT,
            SpawnReason.PATROL,
            SpawnReason.RAID,
            SpawnReason.REINFORCEMENTS,
            SpawnReason.TRAP,
            SpawnReason.VILLAGE_INVASION);

    private final TaskScheduler scheduler;

    private final BuildMode buildMode;

    /** Whether lobbies are protected at the moment. */
    private final BooleanSupplier enabled;

    /** Players on their way back to the spawn; events come from several threads on Folia. */
    private final Set<UUID> rescued = ConcurrentHashMap.newKeySet();

    public LobbyRules(TaskScheduler scheduler, BuildMode buildMode, BooleanSupplier enabled) {
        this.scheduler = scheduler;
        this.buildMode = buildMode;
        this.enabled = enabled;
    }

    private boolean isProtected(World world) {
        return this.enabled.getAsBoolean() && LobbyGenerator.isLobby(world);
    }

    /** Cancels what changes the world, unless a builder does it. */
    private void protect(Cancellable event, World world, @Nullable Entity cause) {
        if (isProtected(world) && !this.buildMode.isOn(cause)) event.setCancelled(true);
    }

    // region Players
    /** {@code /kill} still works. Mobs may die in the void, otherwise they would fall forever. */
    @EventHandler(ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        Entity entity = event.getEntity();
        if (event.getCause() == DamageCause.KILL || !isProtected(entity.getWorld())) return;
        if (entity instanceof Player player) {
            event.setCancelled(true);
            if (event.getCause() == DamageCause.VOID) rescue(player);
            return;
        }
        if (event.getCause() == DamageCause.VOID) return;
        if (!(event instanceof EntityDamageByEntityEvent attack && this.buildMode.isOn(attack.getDamager()))) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onHunger(FoodLevelChangeEvent event) {
        if (!(event.getEntity() instanceof Player player) || !isProtected(player.getWorld())) return;
        if (event.getFoodLevel() < player.getFoodLevel()) event.setCancelled(true);
    }

    /** Who flies (creative, spectator) is not falling. */
    @EventHandler(ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        if (event.getTo().getY() >= RESCUE_Y) return;
        Player player = event.getPlayer();
        if (!player.isFlying() && isProtected(player.getWorld())) rescue(player);
    }

    /** Back to the spawn of the world: read on the global region, the teleport on the thread of the player. */
    private void rescue(Player player) {
        UUID id = player.getUniqueId();
        if (!this.rescued.add(id)) return;
        World world = player.getWorld();
        Runnable done = () -> this.rescued.remove(id);
        this.scheduler.runGlobal(() -> {
            Location spawn = world.getSpawnLocation().add(0.5, 0, 0.5);
            Runnable teleport = () -> {
                player.setFallDistance(0);
                player.teleportAsync(spawn).whenComplete((arrived, error) -> done.run());
            };
            if (this.scheduler.runOn(player, teleport, done) == null) done.run();
        });
    }
    // endregion

    // region Blocks
    @EventHandler(ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        protect(event, event.getBlock().getWorld(), event.getPlayer());
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        protect(event, event.getBlock().getWorld(), event.getPlayer());
    }

    @EventHandler(ignoreCancelled = true)
    public void onBucketEmpty(PlayerBucketEmptyEvent event) {
        protect(event, event.getBlock().getWorld(), event.getPlayer());
    }

    @EventHandler(ignoreCancelled = true)
    public void onBucketFill(PlayerBucketFillEvent event) {
        protect(event, event.getBlock().getWorld(), event.getPlayer());
    }

    @EventHandler(ignoreCancelled = true)
    public void onHangingPlace(HangingPlaceEvent event) {
        protect(event, event.getEntity().getWorld(), event.getPlayer());
    }

    /** Paintings and item frames; they still drop when a builder removes the block behind them. */
    @EventHandler(ignoreCancelled = true)
    public void onHangingBreak(HangingBreakByEntityEvent event) {
        protect(event, event.getEntity().getWorld(), event.getRemover());
    }

    @EventHandler(ignoreCancelled = true)
    public void onIgnite(BlockIgniteEvent event) {
        protect(event, event.getBlock().getWorld(), event.getPlayer());
    }

    @EventHandler(ignoreCancelled = true)
    public void onBurn(BlockBurnEvent event) {
        protect(event, event.getBlock().getWorld(), null);
    }

    @EventHandler(ignoreCancelled = true)
    public void onEntityExplode(EntityExplodeEvent event) {
        protect(event, event.getLocation().getWorld(), null);
    }

    @EventHandler(ignoreCancelled = true)
    public void onBlockExplode(BlockExplodeEvent event) {
        protect(event, event.getBlock().getWorld(), null);
    }
    // endregion

    @EventHandler(ignoreCancelled = true)
    public void onSpawn(CreatureSpawnEvent event) {
        if (!OWN_SPAWNS.contains(event.getSpawnReason()) || isBackWithRider(event)) return;
        protect(event, event.getEntity().getWorld(), null);
    }

    /** The horse of a player who joins: without it here the game would lose it. New mounts have not lived yet. */
    private static boolean isBackWithRider(CreatureSpawnEvent event) {
        return event.getSpawnReason() == SpawnReason.MOUNT && event.getEntity().getTicksLived() > 0;
    }
}
