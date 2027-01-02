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
package de.datenente.cyberente.space.guards;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.combat.HitRules;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.features.Features;
import de.datenente.cyberente.space.missions.Planet;
import de.datenente.cyberente.space.moon.laser.LaserBolts;
import de.datenente.cyberente.space.moon.station.StationZone;
import de.datenente.cyberente.space.moon.station.StationZone.Station;
import java.util.Optional;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;

/** Guards keep the protected zones on the planets free of monsters, and nobody else is hurt there. */
public final class GuardModule {

    private final Guards guards;

    public GuardModule(
            JavaPlugin plugin,
            TaskScheduler scheduler,
            Messages messages,
            Features features,
            StationZone zone,
            HitRules rules,
            LaserBolts bolts,
            GuardBodies bodies) {
        this.guards = new Guards(new Guards.Services(
                scheduler,
                messages,
                rules,
                bolts,
                block -> stationAt(zone, block),
                GuardPatrol::isWatched,
                features.when(Feature.GUARDS),
                figure -> bodies.wear(figure, GuardModel.STATION)));
        PluginManager events = plugin.getServer().getPluginManager();
        events.registerEvents(new GuardListener(this.guards), plugin);
        events.registerEvents(
                new ZonePeace(
                        this.guards::isProtected, features.when(Feature.SAFE_ZONES), features.when(Feature.GUARDS)),
                plugin);
        new GuardPatrol(scheduler, this.guards, place -> isNear(zone, place)).start();
        features.onChange(Feature.GUARDS, on -> {
            if (!on) this.guards.removeAll();
        });
    }

    /** Only on the planets, whatever else is protected. */
    private static Optional<Station> stationAt(StationZone zone, Block block) {
        return Planet.of(block.getWorld()).isPresent() ? zone.stationAt(block) : Optional.empty();
    }

    private static boolean isNear(StationZone zone, Location place) {
        return Planet.of(place.getWorld()).isPresent() && zone.isNear(place, (int) GuardPatrol.WIDE);
    }

    public void close() {
        this.guards.close();
    }
}
