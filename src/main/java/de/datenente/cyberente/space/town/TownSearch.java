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
package de.datenente.cyberente.space.town;

import de.datenente.cyberente.space.moon.station.StationSite;
import de.datenente.cyberente.space.town.build.TownBlueprint;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/** Where the town could be: in rings around the station, on dry and flat land by its biomes. No chunk is made for that. */
final class TownSearch {

    /** Blocks around the flat ground where it goes over into the landscape. */
    static final int SLOPE = 8;

    /** Everything that changes lies this close to the middle of the town. */
    static final int REACH = TownBlueprint.RADIUS + SLOPE;

    /** Closer the town would be in the zone of the station, see {@link TownModule}. */
    private static final int NEAREST = 136;

    /** Farther nobody would find it by the road. */
    private static final int FARTHEST = 520;

    private static final int STEP = 32;
    private static final int DIRECTIONS = 16;

    /** Between two columns whose biome is asked. */
    private static final int SAMPLE = REACH / 2;

    private static final Set<String> FLAT =
            Set.of("plains", "sunflower_plains", "savanna", "desert", "snowy_plains", "meadow");

    /** Parts of the names: the town would stand in the water or on a slope. */
    private static final List<String> UNFIT =
            List.of("ocean", "river", "swamp", "beach", "shore", "peaks", "slopes", "windswept", "badlands");

    /** The name of the biome of a column. */
    @FunctionalInterface
    interface Biomes {
        String at(int x, int z);
    }

    private record Rated(StationSite site, int hilly) {}

    private TownSearch() {}

    /** All around the station, the nearest first. */
    static List<StationSite> around(StationSite station) {
        List<StationSite> sites = new ArrayList<>();
        for (int distance = NEAREST; distance <= FARTHEST; distance += STEP) {
            for (int i = 0; i < DIRECTIONS; i++) {
                double angle = 2 * Math.PI * i / DIRECTIONS;
                int x = station.x() + (int) Math.round(Math.cos(angle) * distance);
                int z = station.z() + (int) Math.round(Math.sin(angle) * distance);
                sites.add(new StationSite(x, z, false));
            }
        }
        return List.copyOf(sites);
    }

    /** Those on dry land: first all on flat land, then the others; the order is kept within them. */
    static List<StationSite> fitting(List<StationSite> sites, Biomes biomes) {
        return sites.stream()
                .flatMap(site -> rate(site, biomes).stream())
                .sorted(Comparator.comparingInt(Rated::hilly))
                .map(Rated::site)
                .toList();
    }

    private static Optional<Rated> rate(StationSite site, Biomes biomes) {
        int hilly = 0;
        for (int dx = -REACH; dx <= REACH; dx += SAMPLE) {
            for (int dz = -REACH; dz <= REACH; dz += SAMPLE) {
                String biome = biomes.at(site.x() + dx, site.z() + dz);
                if (UNFIT.stream().anyMatch(biome::contains)) return Optional.empty();
                if (!FLAT.contains(biome)) hilly = 1;
            }
        }
        return Optional.of(new Rated(site, hilly));
    }
}
