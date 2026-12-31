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
package de.datenente.cyberente.space.moon.station;

import de.datenente.cyberente.space.missions.Planet;
import de.datenente.cyberente.space.moon.station.StationMarker.Entry;
import de.datenente.cyberente.space.planets.PlanetBase;
import de.datenente.cyberente.space.planets.PlanetStation;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import org.bukkit.World;
import org.jspecify.annotations.Nullable;

/** The finished main stations of all planets, for what is added to each of them. */
public final class MainStations {

    private final MoonStation moon;
    private final LandingPads mars;
    private final List<PlanetStation> planets;

    public MainStations(MoonStation moon, LandingPads mars, List<PlanetStation> planets) {
        this.moon = moon;
        this.mars = mars;
        this.planets = List.copyOf(planets);
    }

    /**
     * A finished one in its world.
     *
     * @param base null on moon and Mars
     */
    record Station(Planet planet, Entry entry, @Nullable PlanetBase base) {

        /** Of its floor, in the world. */
        BlockPos middle() {
            return new BlockPos(
                    this.entry.site().x(), this.entry.floor(), this.entry.site().z());
        }
    }

    /** Runs {@code listener} on the global region for each world whose station is finished, also after a restart. */
    void onReady(Consumer<World> listener) {
        this.moon.onReady(listener);
        this.mars.onReady(listener);
        this.planets.forEach(planet -> planet.onReady(listener));
    }

    /** Empty without a finished one. On the global region. */
    Optional<Station> in(World world) {
        if (LandingPads.isMars(world)) {
            return this.mars.entry(world).filter(Entry::done).map(entry -> new Station(Planet.MARS, entry, null));
        }
        return this.moon
                .entry(world)
                .filter(Entry::done)
                .map(entry -> new Station(Planet.MOON, entry, null))
                .or(() -> this.planets.stream()
                        .flatMap(
                                planet -> planet
                                        .building(world)
                                        .map(entry -> new Station(planet.planet(), entry, planet.base()))
                                        .stream())
                        .findFirst());
    }
}
