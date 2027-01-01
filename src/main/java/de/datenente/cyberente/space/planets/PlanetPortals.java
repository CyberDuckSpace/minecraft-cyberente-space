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
package de.datenente.cyberente.space.planets;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.lobby.LobbyGenerator;
import de.datenente.cyberente.space.missions.Planet;
import de.datenente.cyberente.travel.TravelFade;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.PortalType;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPortalEnterEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;

/**
 * Keeps the new worlds and the old ones apart. The game knows only one nether and one End and would lead there and into the main
 * world. Here the portals of earth and nether lead to each other and those of the End to the earth, and whoever dies comes back on
 * his side. The portals of the old worlds are left to the game.
 */
final class PlanetPortals implements Listener {

    /** Whoever stands in a portal that leads nowhere hears it once in this time. */
    private static final long WAIT_TICKS = 60L;

    /** The planets whose portals lead somewhere. */
    private static final Set<Planet> PORTALS = Set.of(Planet.EARTH, Planet.NETHER, Planet.END);

    private static final Set<String> OLD = Set.of("overworld", "the_nether", "the_end");

    private final TaskScheduler scheduler;
    private final Messages messages;
    private final TravelFade fade;
    private final List<PlanetStation> stations;

    /** Who is on the way, or was told that there is none. */
    private final Set<UUID> busy = ConcurrentHashMap.newKeySet();

    PlanetPortals(TaskScheduler scheduler, Messages messages, TravelFade fade, List<PlanetStation> stations) {
        this.scheduler = scheduler;
        this.messages = messages;
        this.fade = fade;
        this.stations = stations;
    }

    // region Portals
    /**
     * Before the game looks where the portal leads: it would build a platform in the old End for it. Animals and items stay. The
     * gateways of the End lead to another place in the same world.
     */
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onEnter(EntityPortalEnterEvent event) {
        World world = event.getEntity().getWorld();
        if (!isNew(world) || event.getPortalType() == PortalType.END_GATEWAY) return;
        event.setCancelled(true);
        if (event.getEntity() instanceof Player player) travel(player, target(world, event.getPortalType()));
    }

    /** Where a portal leads; empty while there is nothing on the other side. */
    Optional<Location> target(World from, PortalType portal) {
        Planet here = Planet.of(from).orElseThrow();
        // Portals that players build on Verdania lead nowhere
        if (!PORTALS.contains(here)) return Optional.empty();
        if (portal == PortalType.NETHER) {
            return portalOf(here == Planet.NETHER ? Planet.EARTH : Planet.NETHER);
        }
        return arrival(here == Planet.END ? Planet.EARTH : Planet.END);
    }

    /** On the thread of the player. */
    private void travel(Player player, Optional<Location> target) {
        UUID id = player.getUniqueId();
        if (!this.busy.add(id)) return;
        if (target.isEmpty()) {
            this.messages.send(player, "planet.portal-closed");
            this.scheduler.runGlobalLater(() -> this.busy.remove(id), WAIT_TICKS);
            return;
        }
        Location place = target.get();
        this.fade
                .depart(player, place, () -> {
                    // Folia moves nobody who rides something
                    player.leaveVehicle();
                    return player.teleportAsync(place, TeleportCause.PLUGIN);
                })
                .whenComplete((arrived, error) -> this.busy.remove(id));
    }
    // endregion

    // region Deaths
    /** Before the lobby, which takes everybody in if it is the home. */
    @EventHandler(priority = EventPriority.LOW)
    public void onRespawn(PlayerRespawnEvent event) {
        World died = event.getPlayer().getWorld();
        World target = event.getRespawnLocation().getWorld();
        boolean hasBed = event.isBedSpawn() || event.isAnchorSpawn();
        if (isNew(died)) {
            // A bed on the moon or on the earth is fine
            if (hasBed && !isOld(target)) return;
            home(died).ifPresent(event::setRespawnLocation);
        } else if (isOld(died) && isNew(target)) {
            event.setRespawnLocation(Bukkit.getWorlds().getFirst().getSpawnLocation());
        }
    }

    /** The station on the earth, without one that of the world itself; whoever dies on Verdania stays there. */
    private Optional<Location> home(World died) {
        return Planet.of(died)
                .filter(planet -> !PORTALS.contains(planet))
                .flatMap(this::arrival)
                .or(() -> arrival(Planet.EARTH))
                .or(() -> Planet.of(died).flatMap(this::arrival))
                .or(() -> Optional.of(died.getSpawnLocation()));
    }
    // endregion

    private static boolean isNew(World world) {
        return world.getGenerator() instanceof PlanetGenerator;
    }

    /** The main world with its nether and End, unless the lobby is the main world. */
    private static boolean isOld(World world) {
        NamespacedKey key = world.getKey();
        return key.getNamespace().equals(NamespacedKey.MINECRAFT)
                && OLD.contains(key.getKey())
                && !LobbyGenerator.isLobby(world);
    }

    private Optional<Location> arrival(Planet planet) {
        return station(planet).flatMap(station -> station.world().flatMap(station::arrival));
    }

    private Optional<Location> portalOf(Planet planet) {
        return station(planet).flatMap(station -> station.world().flatMap(station::portal));
    }

    private Optional<PlanetStation> station(Planet planet) {
        return this.stations.stream()
                .filter(station -> station.planet() == planet)
                .findFirst();
    }
}
