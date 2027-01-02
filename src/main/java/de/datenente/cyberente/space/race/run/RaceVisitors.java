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
package de.datenente.cyberente.space.race.run;

import com.destroystokyo.paper.event.player.PlayerPostRespawnEvent;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.build.BuildMode;
import de.datenente.cyberente.space.race.world.RaceGenerator;
import de.datenente.cyberente.space.race.world.WayHome;
import java.util.function.BooleanSupplier;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

/**
 * Brings everybody home who is not in a race but should not be where they are: after a crash or a disconnect, after a death,
 * and whoever got into the race world in another way.
 */
public final class RaceVisitors implements Listener {

    private static final long CHECK_TICKS = 5 * 20L;

    /** Other plugins may move a player on the join as well. */
    private static final long JOIN_DELAY_TICKS = 5L;

    private final TaskScheduler scheduler;
    private final BuildMode buildMode;
    private final Races<?> races;
    private final WayHome home;
    private final BooleanSupplier isThereAWorld;

    /** @param isThereAWorld whether there is a race world at the moment */
    public RaceVisitors(
            TaskScheduler scheduler, BuildMode buildMode, Races<?> races, WayHome home, BooleanSupplier isThereAWorld) {
        this.scheduler = scheduler;
        this.buildMode = buildMode;
        this.races = races;
        this.home = home;
        this.isThereAWorld = isThereAWorld;
    }

    public void start() {
        this.scheduler.runGlobalTimer(
                timer -> {
                    if (!this.isThereAWorld.getAsBoolean()) return;
                    for (Player player : Bukkit.getOnlinePlayers()) {
                        this.scheduler.runOn(player, () -> check(player), null);
                    }
                },
                CHECK_TICKS,
                CHECK_TICKS);
    }

    private void check(Player player) {
        if (!RaceGenerator.isRaceWorld(player.getWorld()) || player.isDead()) return;
        if (this.races.isRacing(player.getUniqueId()) || this.buildMode.isOn(player)) return;
        if (player.getGameMode() == GameMode.SPECTATOR && player.hasPermission(BuildMode.PERMISSION)) return;
        this.home.bring(player);
    }

    /** The way home is only saved while somebody is in a race. */
    private void bring(Player player) {
        if (this.home.isAway(player) && !this.races.isRacing(player.getUniqueId())) this.home.bring(player);
    }

    /** Also while the races are switched off: the last ones may still be on their way. */
    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        if (this.home.isAway(player)) this.scheduler.runOnLater(player, () -> bring(player), null, JOIN_DELAY_TICKS);
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onQuit(PlayerQuitEvent event) {
        this.races.quit(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDeath(PlayerDeathEvent event) {
        this.races.died(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onRespawn(PlayerPostRespawnEvent event) {
        Player player = event.getPlayer();
        if (!this.home.isAway(player)) return;
        this.scheduler.runOnLater(
                player,
                () -> {
                    if (this.home.isAway(player)) this.home.bring(player);
                },
                null,
                1);
    }
}
