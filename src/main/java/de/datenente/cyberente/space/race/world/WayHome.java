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
package de.datenente.cyberente.space.race.world;

import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.SpaceKeys;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

/**
 * Where somebody was before the race. It is saved on the player before they leave, together with their place, so they come back
 * after a crash as well: either both are saved or none.
 */
public final class WayHome {

    private static final NamespacedKey WORLD = SpaceKeys.of("race_home_world");

    /** x, y, z, yaw and pitch. */
    private static final NamespacedKey PLACE = SpaceKeys.of("race_home_place");

    private static final int PLACE_SIZE = 5;

    private final Logger logger;
    private final TaskScheduler scheduler;
    private final Supplier<Location> spawn;

    /** @param spawn for players whose world is gone, asked on the global region */
    public WayHome(Logger logger, TaskScheduler scheduler, Supplier<Location> spawn) {
        this.logger = logger;
        this.scheduler = scheduler;
        this.spawn = spawn;
    }

    /** Notes where they are now. On the player's thread. */
    public void remember(Player player) {
        Location place = player.getLocation();
        PersistentDataContainer data = player.getPersistentDataContainer();
        data.set(WORLD, PersistentDataType.STRING, place.getWorld().getUID().toString());
        data.set(
                PLACE,
                PersistentDataType.LIST.doubles(),
                List.of(place.x(), place.y(), place.z(), (double) place.getYaw(), (double) place.getPitch()));
    }

    /** They have gone somewhere else, or never left. On the player's thread. */
    public void forget(Player player) {
        player.getPersistentDataContainer().remove(WORLD);
        player.getPersistentDataContainer().remove(PLACE);
    }

    public boolean isAway(Player player) {
        return player.getPersistentDataContainer().has(WORLD);
    }

    /**
     * Back to where they were, or to the spawn. On the player's thread; the dead have to respawn first.
     *
     * @return whether they are back, ends on any thread
     */
    public CompletableFuture<Boolean> bring(Player player) {
        Optional<Location> home = read(player);
        if (home.isPresent()) return travel(player, home.get());
        CompletableFuture<Boolean> back = new CompletableFuture<>();
        this.scheduler.runGlobal(() -> {
            Location place = this.spawn.get();
            Runnable gone = () -> back.complete(false);
            Runnable go = () -> travel(player, place).thenAccept(back::complete);
            if (this.scheduler.runOn(player, go, gone) == null) gone.run();
        });
        return back;
    }

    private CompletableFuture<Boolean> travel(Player player, Location place) {
        player.leaveVehicle();
        player.setFallDistance(0);
        return player.teleportAsync(place, TeleportCause.PLUGIN)
                .exceptionally(error -> {
                    this.logger.log(Level.WARNING, player.getName() + " could not leave the race", error);
                    return false;
                })
                .thenApply(isBack -> {
                    if (isBack) this.scheduler.runOn(player, () -> arrived(player), null);
                    return isBack;
                });
    }

    private void arrived(Player player) {
        player.setFallDistance(0);
        forget(player);
    }

    private static Optional<Location> read(Player player) {
        PersistentDataContainer data = player.getPersistentDataContainer();
        String id = data.get(WORLD, PersistentDataType.STRING);
        List<Double> place = data.get(PLACE, PersistentDataType.LIST.doubles());
        if (id == null || place == null || place.size() != PLACE_SIZE) return Optional.empty();
        World world = Bukkit.getWorld(UUID.fromString(id));
        if (world == null || RaceGenerator.isRaceWorld(world)) return Optional.empty();
        return Optional.of(new Location(
                world,
                place.get(0),
                place.get(1),
                place.get(2),
                place.get(3).floatValue(),
                place.get(4).floatValue()));
    }
}
