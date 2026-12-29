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
package de.datenente.cyberente.space.verdania;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class VerdaniaTerrainTest {

    private static final VerdaniaTerrain TERRAIN = new VerdaniaTerrain(42);

    @Test
    void theSameSeedGivesTheSameLand() {
        VerdaniaTerrain again = new VerdaniaTerrain(42);
        for (int x = -3000; x < 3000; x += 331) {
            for (int z = -3000; z < 3000; z += 293) {
                assertEquals(TERRAIN.height(x, z), again.height(x, z));
                assertEquals(TERRAIN.biome(x, z), again.biome(x, z));
            }
        }
    }

    /** Then the landing pads are not under water and nobody climbs to the station. */
    @Test
    void theStationStandsOnDryCalmGround() {
        for (long seed = 0; seed < 40; seed++) {
            VerdaniaTerrain terrain = new VerdaniaTerrain(seed);
            int lowest = VerdaniaTerrain.MAX_HEIGHT;
            int highest = VerdaniaTerrain.MIN_HEIGHT;
            for (int x = -52; x <= 52; x += 4) {
                for (int z = -52; z <= 52; z += 4) {
                    int height = terrain.height(x, z);
                    lowest = Math.min(lowest, height);
                    highest = Math.max(highest, height);
                }
            }
            assertTrue(lowest > VerdaniaTerrain.WATER_LEVEL, seed + ": " + lowest);
            assertTrue(highest - lowest <= 10, seed + ": " + lowest + " to " + highest);
        }
    }

    @Test
    void theGroundHasNoCliffs() {
        for (int z = -2500; z < 2500; z += 97) {
            int before = TERRAIN.height(-2500, z);
            for (int x = -2499; x < 2500; x++) {
                int height = TERRAIN.height(x, z);
                assertTrue(Math.abs(height - before) <= 2, x + " " + z);
                before = height;
            }
        }
    }

    @Test
    void thereAreLakesAndBothBiomes() {
        Map<VerdaniaBiome, Integer> biomes = new EnumMap<>(VerdaniaBiome.class);
        int lakes = 0;
        int all = 0;
        for (int x = -4000; x < 4000; x += 80) {
            for (int z = -4000; z < 4000; z += 80) {
                all++;
                biomes.merge(TERRAIN.biome(x, z), 1, Integer::sum);
                if (TERRAIN.height(x, z) < VerdaniaTerrain.WATER_LEVEL) lakes++;
            }
        }
        double share = (double) lakes / all;
        assertTrue(share > 0.03 && share < 0.35, "lakes " + share);
        for (VerdaniaBiome biome : VerdaniaBiome.values()) {
            assertTrue(biomes.getOrDefault(biome, 0) > all / 10, biomes.toString());
        }
    }
}
