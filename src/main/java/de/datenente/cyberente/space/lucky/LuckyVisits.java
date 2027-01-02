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
package de.datenente.cyberente.space.lucky;

import com.destroystokyo.paper.event.player.PlayerSetSpawnEvent;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.worlds.SpawnReturn;
import de.datenente.cyberente.space.worlds.WorldChangedEvent;
import java.util.function.Consumer;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerRespawnEvent;

/**
 * Coming, falling and dying: all ways lead to the start island.
 */
final class LuckyVisits implements Listener {

    /** Below every island. */
    static final int FALL_Y = 70;

    private final Messages messages;
    private final SpawnReturn spawnReturn;
    private final Consumer<Player> onLost;

    /** @param onLost for whoever falls or dies, on his thread */
    LuckyVisits(Messages messages, SpawnReturn spawnReturn, Consumer<Player> onLost) {
        this.messages = messages;
        this.spawnReturn = spawnReturn;
        this.onLost = onLost;
    }

    @EventHandler(ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        if (event.getTo().getY() >= FALL_Y || player.isFlying() || player.isDead()) return;
        if (LuckyGenerator.hasIslands(player.getWorld())) back(player);
    }

    /** Who rides something, does not move for the server. */
    @EventHandler(ignoreCancelled = true)
    public void onVoid(EntityDamageEvent event) {
        if (event.getCause() != DamageCause.VOID || !(event.getEntity() instanceof Player player)) return;
        if (!LuckyGenerator.hasIslands(player.getWorld())) return;
        event.setCancelled(true);
        back(player);
    }

    private void back(Player player) {
        this.onLost.accept(player);
        player.sendActionBar(this.messages.text("lucky.fallen"));
        this.spawnReturn.rescue(player);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDeath(PlayerDeathEvent event) {
        if (LuckyGenerator.hasIslands(event.getPlayer().getWorld())) this.onLost.accept(event.getPlayer());
    }

    /** After everybody who decides for the other worlds. Folia reports no respawns, see {@link #follow}. */
    @EventHandler(priority = EventPriority.HIGH)
    public void onRespawn(PlayerRespawnEvent event) {
        if (!LuckyGenerator.hasIslands(event.getPlayer().getWorld())) return;
        event.setRespawnLocation(StartIsland.arrival(event.getPlayer().getWorld()));
    }

    /** On Folia, on his thread. */
    void follow(Player player, World diedIn) {
        if (LuckyGenerator.hasIslands(diedIn)) player.teleportAsync(StartIsland.arrival(diedIn));
    }

    /** A bed here would be the one for all other worlds as well. */
    @EventHandler(ignoreCancelled = true)
    public void onSetSpawn(PlayerSetSpawnEvent event) {
        if (LuckyGenerator.hasIslands(event.getPlayer().getWorld())) event.setCancelled(true);
    }

    @EventHandler
    public void onChangedWorld(WorldChangedEvent event) {
        Player player = event.getPlayer();
        if (LuckyGenerator.hasIslands(player.getWorld())) this.messages.send(player, "lucky.welcome-game");
    }
}
