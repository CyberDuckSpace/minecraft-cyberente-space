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

import de.datenente.cyberente.configuration.WorldsConfig;
import de.datenente.cyberente.platform.ServerPlatform;
import de.datenente.cyberente.restart.CriticalWork;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.missions.Planet;
import de.datenente.cyberente.utils.worlds.CustomWorldCreator;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Predicate;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.World;

/**
 * Makes the worlds of the planets that are switched on, one after the other. A world of this name that is not known is never
 * touched: somebody has put it there.
 */
final class PlanetWorlds {

    /** The other worlds are loaded by then. */
    private static final long START_DELAY_TICKS = 60L;

    /** Between two worlds, so the server can catch its breath. */
    private static final long NEXT_DELAY_TICKS = 100L;

    private final Logger logger;
    private final TaskScheduler scheduler;
    private final ServerPlatform platform;
    private final WorldsConfig worlds;
    private final CriticalWork critical;
    private final List<PlanetStation> stations;
    private final Predicate<Planet> enabled;

    /** One round is enough, it looks again before each world. */
    private boolean working;

    PlanetWorlds(
            Logger logger,
            TaskScheduler scheduler,
            ServerPlatform platform,
            WorldsConfig worlds,
            CriticalWork critical,
            List<PlanetStation> stations,
            Predicate<Planet> enabled) {
        this.logger = logger;
        this.scheduler = scheduler;
        this.platform = platform;
        this.worlds = worlds;
        this.critical = critical;
        this.stations = stations;
        this.enabled = enabled;
    }

    void start() {
        this.scheduler.runGlobalLater(this::createMissing, START_DELAY_TICKS);
    }

    /** Also after a planet was switched on. From any thread. */
    void refresh() {
        this.scheduler.runGlobal(this::createMissing);
    }

    private void createMissing() {
        if (this.working) return;
        this.working = true;
        create(0);
    }

    private void create(int index) {
        if (index >= this.stations.size()) {
            this.working = false;
            return;
        }
        PlanetPlan plan = this.stations.get(index).plan();
        boolean isNew = this.enabled.test(plan.planet()) && isMissing(plan) && create(plan);
        if (isNew) this.scheduler.runGlobalLater(() -> create(index + 1), NEXT_DELAY_TICKS);
        else create(index + 1);
    }

    /** Whether it can be made; says why not. */
    private boolean isMissing(PlanetPlan plan) {
        String name = plan.world();
        boolean isThere = Bukkit.getWorlds().stream()
                .anyMatch(world -> PlanetGenerator.isOf(world, plan.planet().name()));
        if (isThere) return false;
        if (!this.platform.supportsWorldManagement()) {
            this.logger.warning("World " + name + " is not created: " + this.platform.getName() + " cannot do that");
            return false;
        }
        if (Bukkit.getWorld(name) == null && this.worlds.getWorld(name) == null && !hasFolder(name)) return true;
        this.logger.warning(
                "World " + name + " is not created: there is already one with this name. If it is the one of"
                        + " the planet, /worlds generate " + name + " " + plan.environment() + " " + plan.planet()
                        + " brings it back");
        return false;
    }

    private static boolean hasFolder(String name) {
        Path dimension = Bukkit.getServer()
                .getLevelDirectory()
                .resolve("dimensions")
                .resolve(NamespacedKey.MINECRAFT)
                .resolve(name);
        return Files.exists(dimension)
                || Files.exists(Bukkit.getWorldContainer().toPath().resolve(name));
    }

    /** The server stands still for this; no chunk is made, that comes later and beside the game. */
    private boolean create(PlanetPlan plan) {
        String name = plan.world();
        long start = System.nanoTime();
        try (CriticalWork.Ticket ignored = this.critical.begin("world creation " + name)) {
            World world = CustomWorldCreator.createWorld(name, plan.environment(), plan.generator());
            if (world == null) {
                this.logger.warning("World " + name + " could not be created");
                return true;
            }
            this.worlds.setWorld(name, plan.environment(), plan.planet().name());
            joinGroup(name);
            this.logger.info("World " + name + " is created, the server stood still for "
                    + (System.nanoTime() - start) / 1_000_000 + " ms");
        } catch (RuntimeException ex) {
            this.logger.log(Level.WARNING, "World " + name + " could not be created", ex);
        }
        return true;
    }

    /** The same inventory as on moon and Mars: their group, if the admin has given them one. */
    private void joinGroup(String name) {
        if (this.worlds.getWorldGroupKey(name) != null) return;
        Bukkit.getWorlds().stream()
                .filter(world -> Planet.of(world).filter(Planet::isAirless).isPresent())
                .map(world -> this.worlds.getWorldGroupKey(world.getName()))
                .filter(group -> group != null)
                .findFirst()
                .ifPresent(group -> this.worlds.addWorldGroup(group, name));
    }
}
