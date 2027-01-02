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
package de.datenente.cyberente.space.worlds;

import de.datenente.cyberente.commands.Replies;
import de.datenente.cyberente.configuration.WorldsConfig;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.platform.ServerPlatform;
import de.datenente.cyberente.restart.CriticalWork;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.travel.TravelFade;
import de.datenente.cyberente.utils.worlds.CustomWorldCreator;
import de.datenente.cyberente.utils.worlds.WorldType;
import de.datenente.cyberente.utils.worlds.WorldTypes;
import de.datenente.cyberente.utils.worlds.WorldUnloader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * {@code /worlds tp|generate|remove|delete|forcedelete}: worlds themselves. Generating, unloading
 * and deleting need world management support (Paper, Canvas; not stock Folia, ADR-015).
 */
final class WorldManagement {

    /** Deleting worlds that are not registered in worlds.json (imported, vanilla ...). */
    static final String FORCE_DELETE_PERMISSION = "cyberente.worlds.forcedelete";

    final Logger logger;
    final WorldsConfig worldsConfig;
    private final WorldTypes worldTypes;
    final ServerPlatform platform;
    final TaskScheduler scheduler;

    private final TravelFade fade;

    /** Gets the name of a deleted world: what is kept outside of its files has to go as well. */
    private final Consumer<String> onDeleted;

    /** Creating, unloading and deleting worlds: no server restart meanwhile. */
    final CriticalWork critical;

    final Messages messages;

    WorldManagement(
            Logger logger,
            WorldsConfig worldsConfig,
            WorldTypes worldTypes,
            ServerPlatform platform,
            TaskScheduler scheduler,
            TravelFade fade,
            Consumer<String> onDeleted,
            CriticalWork critical,
            Messages messages) {
        this.critical = critical;
        this.logger = logger;
        this.worldsConfig = worldsConfig;
        this.worldTypes = worldTypes;
        this.platform = platform;
        this.scheduler = scheduler;
        this.fade = fade;
        this.onDeleted = onDeleted;
        this.messages = messages;
    }

    void teleport(CommandSender sender, String world) {
        if (!(sender instanceof Player player)) {
            this.messages.send(sender, "common.player-only");
            return;
        }
        World target = Bukkit.getWorld(world);
        if (target == null) {
            this.messages.send(sender, "worlds.unknown", world);
            return;
        }
        Location spawn = target.getSpawnLocation();
        Supplier<CompletableFuture<Boolean>> journey = () -> {
            // Folia moves nobody who rides something
            player.leaveVehicle();
            return player.teleportAsync(spawn);
        };
        this.fade.depart(player, spawn, journey).whenComplete((success, error) -> {
            if (error == null && Boolean.TRUE.equals(success)) return;
            if (error != null) this.logger.log(Level.WARNING, "Teleport to world " + world + " failed", error);
            Replies.run(this.scheduler, player, () -> this.messages.send(player, "worlds.teleport-failed"));
        });
    }

    void generate(CommandSender sender, String world, String environmentName, String generatorName) {
        World.Environment environment;
        try {
            environment = World.Environment.valueOf(environmentName.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            this.messages.send(sender, "worlds.unknown-environment", environmentName);
            return;
        }
        WorldType type = this.worldTypes.find(generatorName).orElse(null);
        if (type == null || !this.worldTypes.isOffered(type)) {
            this.messages.send(sender, "worlds.unknown-generator", generatorName);
            return;
        }
        // An existing world is fine: generate also imports existing world folders
        if (denyWorldManagement(sender) || denyInvalidWorldName(sender, world)) return;

        this.messages.send(sender, "worlds.creating", world);
        // World creation must run on the global region (Canvas: global tick thread)
        CriticalWork.Ticket work = this.critical.begin("world creation " + world);
        this.scheduler.runGlobal(() -> {
            try (work) {
                CustomWorldCreator.createWorld(world, environment, type.generator());
                this.worldsConfig.setWorld(world, environment, type.id());
                Replies.run(this.scheduler, sender, () -> this.messages.send(sender, "worlds.created", world));
            } catch (RuntimeException ex) {
                this.logger.log(Level.WARNING, "World " + world + " could not be generated", ex);
                Replies.run(this.scheduler, sender, () -> this.messages.send(sender, "worlds.create-failed", world));
            }
        });
    }

    /** Unloads the world (saving it) and removes it from worlds.json; the folder stays. */
    void remove(CommandSender sender, String world) {
        if (denyWorldManagement(sender)) return;
        if (Bukkit.getWorld(world) == null && this.worldsConfig.getWorld(world) != null) {
            this.worldsConfig.removeWorld(world);
            this.messages.send(sender, "worlds.removed", world);
            return;
        }
        this.messages.send(sender, "worlds.unloading", world);
        CriticalWork.Ticket work = this.critical.begin("world unload " + world);
        CustomWorldCreator.unloadWorld(world, true, this.scheduler, this.worldUnloader(), this::teleportFailed)
                .whenComplete((unloaded, error) -> work.close())
                .whenComplete((unloaded, error) -> this.scheduler.runGlobal(() -> {
                    if (error != null || !unloaded) {
                        if (error != null)
                            this.logger.log(Level.WARNING, "World " + world + " could not be unloaded", error);
                        Replies.run(
                                this.scheduler,
                                sender,
                                () -> this.messages.send(sender, "worlds.unload-failed", world));
                        return;
                    }
                    this.worldsConfig.removeWorld(world);
                    Replies.run(this.scheduler, sender, () -> this.messages.send(sender, "worlds.removed", world));
                }));
    }

    /**
     * {@code /worlds delete}: only worlds registered via {@code /worlds generate} (worlds.json). A world without files
     * only loses its entry.
     */
    void delete(CommandSender sender, String world) {
        if (this.worldsConfig.getWorld(world) == null) {
            this.messages.send(sender, "worlds.not-registered", world);
            return;
        }
        if (denyWorldManagement(sender) || denyInvalidWorldName(sender, world)) return;
        if (Bukkit.getWorld(world) == null && !hasFolder(world)) {
            forget(world);
            this.messages.send(sender, "worlds.deleted", world);
            return;
        }
        deleteWorld(sender, world);
    }

    private static boolean hasFolder(String world) {
        Path dimension = Bukkit.getServer()
                .getLevelDirectory()
                .resolve("dimensions")
                .resolve(NamespacedKey.MINECRAFT)
                .resolve(world);
        return Files.exists(dimension)
                || Files.exists(Bukkit.getWorldContainer().toPath().resolve(world));
    }

    private void forget(String world) {
        this.worldsConfig.removeWorld(world);
        this.onDeleted.accept(world);
    }

    /** {@code /worlds forcedelete}: any world folder (imported, vanilla …), separate permission. */
    void forceDelete(CommandSender sender, String world) {
        if (!sender.hasPermission(FORCE_DELETE_PERMISSION)) {
            this.messages.send(sender, "worlds.forcedelete-denied");
            return;
        }
        deleteWorld(sender, world);
    }

    void deleteWorld(CommandSender sender, String world) {
        if (denyWorldManagement(sender) || denyInvalidWorldName(sender, world)) return;
        this.messages.send(sender, "worlds.deleting", world);
        CriticalWork.Ticket work = this.critical.begin("world deletion " + world);
        CustomWorldCreator.deleteWorld(world, this.scheduler, this.worldUnloader(), this::teleportFailed)
                .whenComplete((deleted, error) -> work.close())
                .whenComplete((deleted, error) -> this.scheduler.runGlobal(() -> {
                    if (error != null || !deleted) {
                        if (error != null)
                            this.logger.log(Level.WARNING, "World " + world + " could not be deleted", error);
                        Replies.run(
                                this.scheduler,
                                sender,
                                () -> this.messages.send(sender, "worlds.delete-failed", world));
                        return;
                    }
                    forget(world);
                    Replies.run(this.scheduler, sender, () -> this.messages.send(sender, "worlds.deleted", world));
                }));
    }

    boolean denyInvalidWorldName(CommandSender sender, String world) {
        if (CustomWorldCreator.isValidWorldName(world)) return false;
        this.messages.send(sender, "worlds.invalid-name");
        return true;
    }

    boolean denyWorldManagement(CommandSender sender) {
        if (this.platform.supportsWorldManagement()) return false;
        this.messages.send(sender, "worlds.unsupported", this.platform.getName());
        return true;
    }

    /** Only call after {@link #denyWorldManagement(CommandSender)} returned {@code false}. */
    WorldUnloader worldUnloader() {
        return this.platform.getWorldUnloader().orElseThrow();
    }

    /** Players that could not be moved out of a world before unloading; answered on their own thread. */
    void teleportFailed(Player player) {
        this.scheduler.runOn(player, () -> this.messages.send(player, "worlds.teleport-failed"), null);
    }
}
