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

import de.datenente.cyberente.space.town.TownSearch.Biomes;
import de.datenente.cyberente.space.town.road.TownRoad;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import org.bukkit.Material;

/**
 * What the road may cross. Unlike the town it may lead through badlands and over warm seas: what the ground consists of there counts
 * as built everywhere else. For one thread.
 */
final class TownNature implements TownRoad.Nature {

    /** The game mixes the edges of the biomes: the ground of one reaches this far into the next. */
    private static final int BLUR = 6;

    private static final int[][] AROUND = {{0, 0}, {BLUR, 0}, {-BLUR, 0}, {0, BLUR}, {0, -BLUR}};

    /** The game has one biome for so many blocks along each axis. */
    private static final int CELL = 4;

    private record Cell(int x, int z) {}

    private final Biomes biomes;
    private final Map<Cell, String> known = new HashMap<>();

    TownNature(Biomes biomes) {
        this.biomes = biomes;
    }

    @Override
    public boolean has(int x, int z, Material type) {
        if (TownGround.isUntouched(type)) return true;
        String name = type.name();
        if (name.endsWith("TERRACOTTA")) return !name.contains("GLAZED") && isNear("badlands", x, z);
        return (name.contains("CORAL") || type == Material.SEA_PICKLE) && isNear("ocean", x, z);
    }

    private boolean isNear(String biome, int x, int z) {
        return Arrays.stream(AROUND)
                .anyMatch(step -> biomeAt(x + step[0], z + step[1]).contains(biome));
    }

    private String biomeAt(int x, int z) {
        Cell cell = new Cell(Math.floorDiv(x, CELL), Math.floorDiv(z, CELL));
        return this.known.computeIfAbsent(cell, ignored -> this.biomes.at(x, z));
    }
}
