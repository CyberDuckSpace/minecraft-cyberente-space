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
import io.papermc.paper.entity.TeleportFlag;
import io.papermc.paper.event.player.AsyncPlayerSpawnLocationEvent;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;
import org.bukkit.plugin.Plugin;

/**
 * Makes the lobby the home of the server: whoever would appear in the main world appears in the lobby. Players in all
 * other worlds stay there. Without a loaded lobby everything is as in Minecraft.
 */
public final class LobbyHome implements Listener {

    /** How long a join waits for the global region. */
    private static final long WAIT_SECONDS = 5L;

    private final Plugin plugin;
    private final Logger logger;
    private final TaskScheduler scheduler;
    private final BooleanSupplier enabled;

    /** The dome is above the doors. */
    private static final int ROOF_FROM = 4;

    /** Players who are joining in the lobby instead of the main world, and their place there. */
    private final Map<UUID, Location> moved = new ConcurrentHashMap<>();

    public LobbyHome(Plugin plugin, TaskScheduler scheduler, BooleanSupplier enabled) {
        this.plugin = plugin;
        this.logger = plugin.getLogger();
        this.scheduler = scheduler;
        this.enabled = enabled;
    }

    // region Rules
    /** The lobby, if it is the home at the moment. */
    public Optional<World> world() {
        return this.enabled.getAsBoolean() ? lobby() : Optional.empty();
    }

    /** Whether players are kept out of this world: the main world, unless it is a lobby itself. */
    public boolean isHidden(World world) {
        return world.equals(Bukkit.getWorlds().getFirst()) && !LobbyGenerator.isLobby(world) && world().isPresent();
    }

    /** The first loaded lobby, whether it is the home or not. */
    public static Optional<World> lobby() {
        return Bukkit.getWorlds().stream().filter(LobbyGenerator::isLobby).findFirst();
    }

    /** The middle of the spawn block of a lobby. */
    public static Location spawn(World lobby) {
        Location spawn = lobby.getSpawnLocation();
        Location center = spawn.toCenterLocation();
        center.setY(spawn.getY());
        return center;
    }

    /** Where to go instead of this world, empty if it is fine. On the global region. */
    private Optional<Location> insteadOf(World world) {
        return isHidden(world) ? world().map(LobbyHome::spawn) : Optional.empty();
    }

    /**
     * Where somebody without a place of his own comes to, whom the game would put at the spawn of this world. It looks for the
     * ground from above: in the lobby that is the roof of the hall. Empty if it may decide itself. On the global region.
     */
    Optional<Location> arrival(World world) {
        return LobbyGenerator.isLobby(world) ? Optional.of(spawn(world)) : insteadOf(world);
    }

    /** Whether the place is on the dome of a lobby. */
    private static boolean isOnRoof(Location place) {
        if (!LobbyGenerator.isLobby(place.getWorld())) return false;
        double height = place.getY() - LobbyGenerator.FLOOR_Y;
        double beside = Math.hypot(place.getX(), place.getZ());
        return height > ROOF_FROM
                && beside <= LobbyBlueprint.HUB_RADIUS
                && Math.hypot(height, beside) >= LobbyBlueprint.HUB_RADIUS - 1;
    }
    // endregion

    // region Join
    /** Before the player is in a world, on a thread of its own. */
    @EventHandler
    public void onSpawnLocation(AsyncPlayerSpawnLocationEvent event) {
        UUID player = event.getConnection().getProfile().getId();
        if (player != null) this.moved.remove(player);
        Location place = event.getSpawnLocation();
        World world = place.getWorld();
        ask(() -> event.isNewPlayer() ? arrival(world) : insteadOf(world)).ifPresent(lobby -> {
            event.setSpawnLocation(lobby);
            // Nobody rides on the first join
            if (player != null && !event.isNewPlayer()) this.moved.put(player, place);
        });
    }

    private Optional<Location> ask(Supplier<Optional<Location>> question) {
        CompletableFuture<Optional<Location>> answer = new CompletableFuture<>();
        this.scheduler.runGlobal(() -> answer.complete(question.get()));
        try {
            return answer.get(WAIT_SECONDS, TimeUnit.SECONDS);
        } catch (TimeoutException | ExecutionException ex) {
            this.logger.log(Level.WARNING, "Could not ask for the space station, a player joins where he was", ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
        return Optional.empty();
    }

    /**
     * The game puts a horse or boat back under its rider after the join, with its old coordinates and thus far away in the
     * void. First, so the greeting of another server does not separate them before.
     */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        Location before = this.moved.remove(player.getUniqueId());
        if (before != null) this.scheduler.runOnLater(player, () -> dismount(player, before), null, 1);
        // The world where he was is gone, and the game has looked for a place
        else leaveRoof(player);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        this.moved.remove(event.getPlayer().getUniqueId());
    }

    private void dismount(Player player, Location before) {
        Entity vehicle = player.getVehicle();
        if (vehicle == null) return;
        while (vehicle.getVehicle() != null) vehicle = vehicle.getVehicle();
        player.leaveVehicle();
        sendBack(vehicle, before);
        toSpawn(player);
    }

    /** On the player's thread: brings down whom the game has put onto the dome of a lobby. */
    void leaveRoof(Player player) {
        if (!player.isInsideVehicle() && isOnRoof(player.getLocation())) toSpawn(player);
    }

    /** Of the lobby he is in. */
    private void toSpawn(Player player) {
        World lobby = player.getWorld();
        this.scheduler.runGlobal(() -> {
            Location spawn = spawn(lobby);
            this.scheduler.runOn(player, () -> player.teleportAsync(spawn, TeleportCause.PLUGIN), null);
        });
    }

    /**
     * The vehicle stands in a chunk nobody has loaded yet; until then the game does not move it. Both chunks stay loaded
     * until it is back, otherwise the lobby would unload it while the main world still loads. That one comes first, so the
     * vehicle does not fall into the void meanwhile.
     */
    private void sendBack(Entity vehicle, Location before) {
        Location here = vehicle.getLocation();
        load(before)
                .thenCompose(chunk -> load(here))
                .thenRun(() -> this.scheduler.runAt(
                        here,
                        () -> vehicle.teleportAsync(
                                        before, TeleportCause.PLUGIN, TeleportFlag.EntityState.RETAIN_PASSENGERS)
                                .thenAccept(moved -> {
                                    if (!moved)
                                        this.logger.warning(
                                                "A vehicle stays in the space station at " + here.toVector());
                                    release(before);
                                    release(here);
                                })));
    }

    /** Loads the chunk and keeps it until {@link #release}. */
    private CompletableFuture<Chunk> load(Location place) {
        place.getWorld().addPluginChunkTicket(place.getBlockX() >> 4, place.getBlockZ() >> 4, this.plugin);
        return place.getWorld().getChunkAtAsync(place);
    }

    private void release(Location place) {
        place.getWorld().removePluginChunkTicket(place.getBlockX() >> 4, place.getBlockZ() >> 4, this.plugin);
    }
    // endregion
}
