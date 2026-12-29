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

import org.bukkit.util.noise.SimplexOctaveGenerator;

/**
 * Height and biome of the ground of Verdania, only from the seed: soft hills with lakes in between. Around the origin it is calm
 * and dry, the station stands there.
 */
final class VerdaniaTerrain {

    /** The surface of the lakes is the block below. */
    static final int WATER_LEVEL = 63;

    static final int MIN_HEIGHT = 48;
    static final int MAX_HEIGHT = 110;

    /** Full calm up to the first distance from the origin, none from the second. */
    private static final double CALM_START = 80;

    private static final double CALM_END = 220;

    private static final double BASE = 71;
    private static final double HILLS = 24;
    private static final double CALM_HILLS = 0.1;
    private static final double BUMPS = 2.5;

    private static final double HILL_SCALE = 0.006;
    private static final double BUMP_SCALE = 0.03;
    private static final double BIOME_SCALE = 0.0025;

    /** The noise of the biomes has to be above this. */
    private static final double GROVE = 0.12;

    private final SimplexOctaveGenerator hills;
    private final SimplexOctaveGenerator bumps;
    private final SimplexOctaveGenerator groves;

    VerdaniaTerrain(long seed) {
        this.hills = noise(seed, 4, HILL_SCALE);
        this.bumps = noise(seed + 1, 2, BUMP_SCALE);
        this.groves = noise(seed + 2, 2, BIOME_SCALE);
    }

    private static SimplexOctaveGenerator noise(long seed, int octaves, double scale) {
        SimplexOctaveGenerator noise = new SimplexOctaveGenerator(seed, octaves);
        noise.setScale(scale);
        return noise;
    }

    private static double sample(SimplexOctaveGenerator noise, int x, int z) {
        return noise.noise(x, z, 2, 0.5, true);
    }

    /** The first block above the ground: air or water. */
    int height(int x, int z) {
        double t = Math.clamp((Math.hypot(x, z) - CALM_START) / (CALM_END - CALM_START), 0.0, 1.0);
        double wild = t * t * (3 - 2 * t);
        double hills = sample(this.hills, x, z) * HILLS * (CALM_HILLS + (1 - CALM_HILLS) * wild);
        double height = BASE + hills + sample(this.bumps, x, z) * BUMPS;
        return (int) Math.clamp(Math.round(height), MIN_HEIGHT, MAX_HEIGHT);
    }

    VerdaniaBiome biome(int x, int z) {
        return sample(this.groves, x, z) > GROVE ? VerdaniaBiome.GROVE : VerdaniaBiome.JUNGLE;
    }
}
