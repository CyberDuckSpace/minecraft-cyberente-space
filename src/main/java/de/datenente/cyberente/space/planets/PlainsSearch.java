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

import de.datenente.cyberente.space.moon.station.StationSite;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Looks for flat land without a forest by the biomes alone: no chunk is made for that. Nearest first, on any thread. */
final class PlainsSearch {

    /** Between two places (blocks). */
    static final int STEP = 96;

    /** So many rings around the middle of the world, about three kilometres. */
    private static final int RINGS = 32;

    /** Half the width of the ground that is looked at. */
    private static final int REACH = 48;

    private static final int FOUND = 8;
    private static final Set<String> FLAT =
            Set.of("plains", "sunflower_plains", "savanna", "desert", "snowy_plains", "meadow");

    /** The name of the biome of a column. */
    @FunctionalInterface
    interface Biomes {
        String at(int x, int z);
    }

    private PlainsSearch() {}

    /** The nearest ones; the middle of the world if there is nothing flat anywhere. */
    static List<StationSite> search(Biomes biomes) {
        List<StationSite> found = new ArrayList<>();
        for (int ring = 0; ring <= RINGS && found.size() < FOUND; ring++) {
            for (int x = -ring; x <= ring; x++) {
                for (int z = -ring; z <= ring; z++) {
                    if (Math.max(Math.abs(x), Math.abs(z)) != ring || found.size() >= FOUND) continue;
                    if (isFlat(biomes, x * STEP, z * STEP)) found.add(new StationSite(x * STEP, z * STEP, true));
                }
            }
        }
        if (found.isEmpty()) found.add(new StationSite(0, 0, true));
        return List.copyOf(found);
    }

    private static boolean isFlat(Biomes biomes, int middleX, int middleZ) {
        for (int x = -REACH; x <= REACH; x += REACH) {
            for (int z = -REACH; z <= REACH; z += REACH) {
                if (!FLAT.contains(biomes.at(middleX + x, middleZ + z))) return false;
            }
        }
        return true;
    }
}
