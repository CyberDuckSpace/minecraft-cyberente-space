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

import de.datenente.cyberente.configuration.WorldsConfig;
import de.datenente.cyberente.platform.ServerPlatform;
import de.datenente.cyberente.restart.CriticalWork;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.moon.MoonRules;
import de.datenente.cyberente.utils.worlds.CustomWorldCreator;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Stream;
import org.bukkit.Bukkit;
import org.bukkit.Difficulty;
import org.bukkit.GameRules;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.generator.ChunkGenerator;
import org.jspecify.annotations.Nullable;

/**
 * The world of the races. It is there while the races are switched on, and new after every start: whatever a crash left
 * behind goes with the old one. It is not in {@code worlds.json}, so nobody loads or deletes it but this class, and a folder
 * without our mark is never touched.
 *
 * <p>Everything on the global region. Stock Folia cannot create worlds: there are no races then.
 */
public final class RaceWorld {

    static final String NAME = "space_races";

    /** In the folder of the world, so no world of an admin is deleted. */
    static final String MARK = "cyberente-races";

    private static final long NOON = 6000L;

    /** What it needs of the core. */
    public record Services(
            Logger logger,
            TaskScheduler scheduler,
            ServerPlatform platform,
            WorldsConfig worldsConfig,
            CriticalWork critical) {}

    private final Services services;
    private final ChunkGenerator generator;
    private boolean isWanted;

    /** It is being created or deleted. */
    private boolean isBusy;

    private volatile @Nullable World world;

    public RaceWorld(Services services, ChunkGenerator generator) {
        this.services = services;
        this.generator = generator;
    }

    /** Empty while it is not there. From any thread. */
    public Optional<World> world() {
        return Optional.ofNullable(this.world);
    }

    public void open() {
        if (!this.services.platform().supportsWorldManagement()) {
            this.services
                    .logger()
                    .warning("No races: " + this.services.platform().getName() + " cannot create worlds");
            return;
        }
        this.isWanted = true;
        goOn();
    }

    /** Nobody should be there any more; whoever is goes to the main world. */
    public void close() {
        this.isWanted = false;
        goOn();
    }

    private void goOn() {
        if (this.isBusy || this.isWanted == (this.world != null)) return;
        this.isBusy = true;
        CriticalWork.Ticket work = this.services.critical().begin("race world");
        boolean isCreated = this.isWanted;
        CompletableFuture<Void> done = isCreated ? create() : delete();
        done.whenComplete((ignored, error) -> this.services.scheduler().runGlobal(() -> {
            work.close();
            this.isBusy = false;
            if (error == null) {
                goOn();
                return;
            }
            // The server keeps it: it can be used again or deleted later
            if (!isCreated) this.world = Bukkit.getWorld(NAME);
            this.services
                    .logger()
                    .log(Level.WARNING, "The race world could not be " + (isCreated ? "created" : "deleted"), error);
        }));
    }

    // region Create
    private CompletableFuture<Void> create() {
        Path folder = Bukkit.getServer()
                .getLevelDirectory()
                .resolve("dimensions")
                .resolve(NamespacedKey.MINECRAFT)
                .resolve(NAME);
        if (Bukkit.getWorld(NAME) != null || Files.exists(folder) && !Files.exists(folder.resolve(MARK))) {
            return CompletableFuture.failedFuture(
                    new IllegalStateException("there is another world with the name " + NAME));
        }
        CompletableFuture<?> isGone =
                Files.exists(folder) ? deleteFolder() : CompletableFuture.completedFuture(Boolean.TRUE);
        CompletableFuture<Void> created = new CompletableFuture<>();
        isGone.thenRunAsync(() -> mark(folder), this.services.scheduler()::runAsync)
                .whenComplete((ignored, error) -> {
                    if (error != null) created.completeExceptionally(error);
                    else this.services.scheduler().runGlobal(() -> load(created));
                });
        return created;
    }

    private static void mark(Path folder) {
        try {
            Files.createDirectories(folder);
            Files.writeString(folder.resolve(MARK), "Races of CyberEnte-Space, deleted at every start");
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    private void load(CompletableFuture<Void> created) {
        World made = null;
        try {
            made = CustomWorldCreator.createWorld(NAME, World.Environment.NORMAL, this.generator);
            if (made == null) throw new IllegalStateException("the server did not create it");
            made.setAutoSave(false);
            made.setDifficulty(Difficulty.PEACEFUL);
            made.setGameRule(GameRules.SPAWN_MOBS, false);
            made.setGameRule(GameRules.ADVANCE_TIME, false);
            made.setGameRule(GameRules.ADVANCE_WEATHER, false);
            made.setGameRule(GameRules.RANDOM_TICK_SPEED, 0);
            made.setTime(NOON);
            joinGroup();
            this.world = made;
            created.complete(null);
        } catch (RuntimeException ex) {
            // If it is there it is ours: without this nobody would delete it
            this.world = made;
            created.completeExceptionally(ex);
        }
    }

    /** Players have the same items there as on the moon. */
    private void joinGroup() {
        WorldsConfig config = this.services.worldsConfig();
        String group = groupOf(
                        Bukkit.getWorlds().stream().filter(MoonRules::isMoon).map(World::getName),
                        config::getWorldGroupKey)
                .orElse(null);
        String present = config.getWorldGroupKey(NAME);
        if (group == null || group.equals(present)) return;
        if (present != null) config.removeWorldGroup(present, NAME);
        config.addWorldGroup(group, NAME);
    }

    /** Of the first moon that is in one; not every moon is. */
    static Optional<String> groupOf(Stream<String> moons, Function<String, @Nullable String> groups) {
        return moons.map(groups).filter(Objects::nonNull).findFirst();
    }
    // endregion

    // region Delete
    private CompletableFuture<Void> delete() {
        this.world = null;
        String group = this.services.worldsConfig().getWorldGroupKey(NAME);
        return deleteFolder().thenAccept(isGone -> {
            if (!isGone) throw new IllegalStateException("the server keeps it");
            this.services.scheduler().runGlobal(() -> {
                // Not if it was created again meanwhile
                if (group != null && this.world == null)
                    this.services.worldsConfig().removeWorldGroup(group, NAME);
            });
        });
    }

    private CompletableFuture<Boolean> deleteFolder() {
        return CustomWorldCreator.deleteWorld(
                NAME,
                this.services.scheduler(),
                this.services.platform().getWorldUnloader().orElseThrow(),
                player -> this.services.logger().warning(player.getName() + " could not leave the race world"));
    }
    // endregion
}
