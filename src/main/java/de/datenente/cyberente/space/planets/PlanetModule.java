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

import de.datenente.cyberente.core.CyberEnteCore;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.features.Features;
import de.datenente.cyberente.space.moon.station.StationZone;
import de.datenente.cyberente.travel.TravelFade;
import de.datenente.cyberente.utils.worlds.WorldType;
import de.datenente.cyberente.utils.worlds.WorldTypes;
import java.util.List;
import java.util.logging.Logger;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.WorldLoadEvent;
import org.bukkit.event.world.WorldUnloadEvent;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Earth, nether and End of space: worlds of their own that are protected as a whole, each with a station. See {@link PlanetPlan}.
 * Once made they stay as they are when they are switched off, only no way leads there any more.
 */
public final class PlanetModule implements Listener {

    /** The world and its spawn are ready by then. */
    private static final long START_DELAY_TICKS = 100L;

    private final TaskScheduler scheduler;
    private final List<PlanetStation> stations;

    public PlanetModule(
            JavaPlugin plugin,
            CyberEnteCore core,
            TaskScheduler scheduler,
            Messages messages,
            Features features,
            TravelFade fade,
            StationZone zone) {
        this.scheduler = scheduler;
        Logger logger = plugin.getLogger();
        this.stations = PlanetPlan.all(scheduler).stream()
                .map(plan -> new PlanetStation(logger, scheduler, plan, features.when(plan.feature())))
                .toList();
        zone.protectAll(world -> world.getGenerator() instanceof PlanetGenerator);
        PlanetWorlds worlds = new PlanetWorlds(
                logger,
                scheduler,
                core.getPlatform(),
                core.getWorldsConfig(),
                core.getCriticalWork(),
                this.stations,
                planet -> features.isOn(planet.feature()));
        WorldTypes types = core.getWorldTypes();
        for (PlanetStation station : this.stations) {
            WorldType type =
                    new WorldType(station.planet().name(), station.plan().generator(), false);
            types.register(type);
            types.offerWhile(type, features.when(station.feature()));
            station.protect(zone);
            features.onChange(station.feature(), on -> {
                if (!on) return;
                worlds.refresh();
                scheduler.runGlobal(() -> Bukkit.getWorlds().forEach(station::start));
            });
        }
        for (Listener listener : List.of(
                this, new PlanetPortals(scheduler, messages, fade, this.stations), new PlanetSpawns(this.stations))) {
            plugin.getServer().getPluginManager().registerEvents(listener, plugin);
        }
        worlds.start();
    }

    @EventHandler
    public void onWorldLoad(WorldLoadEvent event) {
        World world = event.getWorld();
        if (!(world.getGenerator() instanceof PlanetGenerator)) return;
        this.scheduler.runGlobalLater(() -> this.stations.forEach(station -> station.start(world)), START_DELAY_TICKS);
    }

    @EventHandler
    public void onWorldUnload(WorldUnloadEvent event) {
        this.stations.forEach(station -> station.forget(event.getWorld()));
    }

    /** In the order of the menus. */
    public List<PlanetStation> stations() {
        return this.stations;
    }
}
