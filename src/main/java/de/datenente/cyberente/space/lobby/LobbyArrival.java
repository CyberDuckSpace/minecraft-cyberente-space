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
import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.missions.Planet;
import de.datenente.cyberente.space.worlds.WorldChangedEvent;
import de.datenente.cyberente.travel.TravelFade;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.BooleanSupplier;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jspecify.annotations.Nullable;

/**
 * Players from another server arrive in the lobby instead of where they were last, which can be in mid-air. Their place is
 * saved on them, so they can go back as long as they are in the lobby, also after a restart. Not into the main world, if
 * {@link LobbyHome} hides it.
 */
public final class LobbyArrival implements Listener {

    private static final NamespacedKey WORLD_KEY = SpaceKeys.of("last_world");

    /** x, y, z, yaw and pitch. */
    private static final NamespacedKey PLACE_KEY = SpaceKeys.of("last_place");

    private static final int PLACE_SIZE = 5;

    private final TaskScheduler scheduler;
    private final BooleanSupplier enabled;
    private final Messages messages;
    private final LobbyHome home;
    private final TravelFade fade;

    public LobbyArrival(
            TaskScheduler scheduler, BooleanSupplier enabled, Messages messages, LobbyHome home, TravelFade fade) {
        this.scheduler = scheduler;
        this.enabled = enabled;
        this.messages = messages;
        this.home = home;
        this.fade = fade;
    }

    // region Arrive
    /** On the player's thread. Without a lobby the player stays where they are. */
    public void arrive(Player player) {
        if (!this.enabled.getAsBoolean()) return;
        LobbyHome.lobby().ifPresent(lobby -> {
            Location last = player.getLocation();
            player.leaveVehicle();
            // The world spawn is world data, on Folia it belongs to the global region
            this.scheduler.runGlobal(() -> {
                Location spawn = LobbyHome.spawn(lobby);
                this.scheduler.runOn(
                        player,
                        () -> travel(player, spawn).thenAccept(moved -> {
                            if (moved) this.scheduler.runOn(player, () -> arrived(player, last), null);
                        }),
                        null);
            });
        });
    }

    private void arrived(Player player, Location last) {
        // Who left from the lobby may still have a place to go back to
        if (!LobbyGenerator.isLobby(last.getWorld())) save(player, last);
        Location place = read(player);
        player.sendMessage(
                place == null
                        ? this.messages.text("space-station.arrived")
                        : wayBack(this.messages, place, Bukkit.getWorlds().getFirst()));
    }

    /** The greeting with where {@code /return} leads. Without the height: who was flying gets to the ground below. */
    static Component wayBack(Messages messages, Location place, World mainWorld) {
        World world = place.getWorld();
        String name = Planet.of(world)
                .map(planet -> messages.raw(planet.nameKey()))
                .orElseGet(() -> world.equals(mainWorld) ? messages.raw("space-station.main-world") : world.getName());
        return messages.text("space-station.arrived-return", name, place.getBlockX(), place.getBlockZ());
    }
    // endregion

    private CompletableFuture<Boolean> travel(Player player, Location target) {
        return this.fade.depart(player, target, () -> player.teleportAsync(target, TeleportCause.PLUGIN));
    }

    // region Go back
    /** For {@code /return}, on the player's thread. */
    void goBack(Player player) {
        if (!LobbyGenerator.isLobby(player.getWorld())) {
            this.messages.send(player, "space-station.return.only-in-station");
            return;
        }
        Location last = read(player);
        if (last == null) {
            this.messages.send(player, "space-station.return.nothing");
            return;
        }
        last.getWorld()
                .getChunkAtAsync(last)
                .thenRun(() -> this.scheduler.runAt(last, () -> {
                    Optional<Location> ground = ground(last);
                    this.scheduler.runOn(player, () -> goBack(player, ground), null);
                }));
    }

    private void goBack(Player player, Optional<Location> ground) {
        if (ground.isEmpty()) {
            this.messages.send(player, "space-station.return.unsafe");
            return;
        }
        player.leaveVehicle();
        travel(player, ground.get()).thenAccept(moved -> {
            if (moved)
                this.scheduler.runOn(player, () -> this.messages.send(player, "space-station.return.done"), null);
        });
    }

    /** The place itself or the ground below it: the player may have been flying. Empty above the void and lava. */
    static Optional<Location> ground(Location place) {
        Block feet = place.getBlock();
        while (feet.getY() > place.getWorld().getMinHeight()) {
            if (feet.isLiquid()) {
                boolean water = feet.getType() == Material.WATER;
                return water ? Optional.of(at(place, feet)) : Optional.empty();
            }
            Block below = feet.getRelative(BlockFace.DOWN);
            if (!below.isPassable()) return Optional.of(at(place, feet));
            feet = below;
        }
        return Optional.empty();
    }

    private static Location at(Location place, Block feet) {
        if (feet.getY() == place.getBlockY()) return place;
        Location ground = place.clone();
        ground.setY(feet.getY());
        return ground;
    }
    // endregion

    // region Saved place
    /** Whoever leaves the lobby in another way has decided where to go. */
    @EventHandler
    public void onChangedWorld(WorldChangedEvent event) {
        if (!LobbyGenerator.isLobby(event.getFrom())) return;
        PersistentDataContainer data = event.getPlayer().getPersistentDataContainer();
        data.remove(WORLD_KEY);
        data.remove(PLACE_KEY);
    }

    private static void save(Player player, Location last) {
        PersistentDataContainer data = player.getPersistentDataContainer();
        data.set(WORLD_KEY, PersistentDataType.STRING, last.getWorld().getUID().toString());
        data.set(
                PLACE_KEY,
                PersistentDataType.LIST.doubles(),
                List.of(last.x(), last.y(), last.z(), (double) last.getYaw(), (double) last.getPitch()));
    }

    /** Null without one, or if its world is gone or hidden. */
    private @Nullable Location read(Player player) {
        PersistentDataContainer data = player.getPersistentDataContainer();
        String id = data.get(WORLD_KEY, PersistentDataType.STRING);
        List<Double> place = data.get(PLACE_KEY, PersistentDataType.LIST.doubles());
        if (id == null || place == null || place.size() != PLACE_SIZE) return null;
        World world = Bukkit.getWorld(UUID.fromString(id));
        if (world == null || this.home.isHidden(world)) return null;
        return new Location(
                world,
                place.get(0),
                place.get(1),
                place.get(2),
                place.get(3).floatValue(),
                place.get(4).floatValue());
    }
    // endregion
}
