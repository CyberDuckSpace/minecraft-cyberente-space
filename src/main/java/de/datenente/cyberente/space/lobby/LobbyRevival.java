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

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.modes.SpaceMode;
import de.datenente.cyberente.space.worlds.FoliaRespawns;
import de.datenente.cyberente.warps.WarpCommand;
import java.util.function.BooleanSupplier;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerRespawnEvent.RespawnReason;

/**
 * With the lobby as home whoever died comes back in its {@link LobbyBay}, from every world and also with a bed or an
 * anchor. Until there is a bay they come back at the spawn of the lobby.
 *
 * <p>Folia reports no respawns: there they follow once they are back, see {@link FoliaRespawns}.
 */
public final class LobbyRevival implements Listener {

    private final TaskScheduler scheduler;
    private final Messages messages;
    private final LobbyHome home;
    private final LobbyBay bay;
    private final SpaceMode mode;
    private final BooleanSupplier warps;
    private final Rebirth rebirth;

    /** @param warps whether there is a {@code /warp} at the moment */
    LobbyRevival(
            TaskScheduler scheduler,
            Messages messages,
            LobbyHome home,
            LobbyBay bay,
            SpaceMode mode,
            BooleanSupplier warps,
            Rebirth rebirth) {
        this.scheduler = scheduler;
        this.messages = messages;
        this.home = home;
        this.bay = bay;
        this.mode = mode;
        this.warps = warps;
        this.rebirth = rebirth;
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        // Nobody leaves a minigame by dying
        if (!this.mode.hasTrade(event.getPlayer().getWorld())) return;
        if (event.getRespawnReason() == RespawnReason.END_PORTAL) toSpawn(event);
        else this.home.world().ifPresentOrElse(lobby -> revive(event, lobby), () -> toSpawn(event));
    }

    /** A bed or an anchor counts, also one in the main world: the lobby is not the home, or the way back from the End is no death. */
    private void toSpawn(PlayerRespawnEvent event) {
        if (event.isBedSpawn() || event.isAnchorSpawn()) return;
        this.home.arrival(event.getRespawnLocation().getWorld()).ifPresent(event::setRespawnLocation);
    }

    private void revive(PlayerRespawnEvent event, World lobby) {
        event.setRespawnLocation(place(lobby));
        // The player is not back yet
        Player player = event.getPlayer();
        this.scheduler.runOnLater(player, () -> greet(player), null, 1);
    }

    /** On Folia, on his thread. */
    public void follow(Player player, World diedIn) {
        if (!this.mode.hasTrade(diedIn)) return;
        this.home
                .world()
                .ifPresentOrElse(
                        lobby -> follow(player, lobby, () -> greet(player)), () -> this.home.leaveRoof(player));
    }

    private void follow(Player player, World lobby, Runnable arrived) {
        Location bay = LobbyBay.entrance(lobby);
        lobby.getChunkAtAsync(bay)
                .thenRun(() -> this.scheduler.runAt(bay, () -> {
                    Location place = place(lobby);
                    this.scheduler.runOn(
                            player,
                            () -> player.teleportAsync(place)
                                    .thenRun(() -> this.scheduler.runOn(player, arrived, null)),
                            null);
                }));
    }

    private Location place(World lobby) {
        return this.bay.arrival(lobby).orElseGet(() -> LobbyHome.spawn(lobby));
    }

    private void greet(Player player) {
        this.rebirth.start(player);
        boolean travels = this.warps.getAsBoolean() && player.hasPermission(WarpCommand.PERMISSION);
        this.messages.send(player, travels ? "space-station.revived-warp" : "space-station.revived");
    }
}
