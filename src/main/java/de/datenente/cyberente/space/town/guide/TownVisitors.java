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
package de.datenente.cyberente.space.town.guide;

import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.town.TownPlace;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Function;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

/** Notices who comes into a town on foot. */
final class TownVisitors implements Listener {

    private static final long PERIOD_TICKS = 20;

    private final TaskScheduler scheduler;
    private final Function<World, Optional<TownPlace>> towns;
    private final BooleanSupplier enabled;
    private final Consumer<Player> onArrival;
    private final Consumer<Player> onLeave;
    private final Visits visits = new Visits();

    /**
     * @param onArrival once for each visit, on the thread of the player
     * @param onLeave whoever leaves the server
     */
    TownVisitors(
            TaskScheduler scheduler,
            Function<World, Optional<TownPlace>> towns,
            BooleanSupplier enabled,
            Consumer<Player> onArrival,
            Consumer<Player> onLeave) {
        this.scheduler = scheduler;
        this.towns = towns;
        this.enabled = enabled;
        this.onArrival = onArrival;
        this.onLeave = onLeave;
    }

    void start() {
        this.scheduler.runGlobalTimer(task -> lookAround(), PERIOD_TICKS, PERIOD_TICKS);
    }

    private void lookAround() {
        if (!this.enabled.getAsBoolean()) {
            this.visits.clear();
            return;
        }
        for (Player player : Bukkit.getOnlinePlayers()) this.scheduler.runOn(player, () -> check(player), null);
    }

    /** On the thread of the player. Whoever flies or drives through is not visiting. */
    void check(Player player) {
        Optional<TownPlace> town = this.towns.apply(player.getWorld());
        if (town.isEmpty() || player.isInsideVehicle() || player.getGameMode() == GameMode.SPECTATOR) return;
        if (town.get().isInside(player.getLocation()) && this.visits.arrives(player.getUniqueId(), System.nanoTime())) {
            this.onArrival.accept(player);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        this.visits.forget(event.getPlayer().getUniqueId());
        this.onLeave.accept(event.getPlayer());
    }
}
