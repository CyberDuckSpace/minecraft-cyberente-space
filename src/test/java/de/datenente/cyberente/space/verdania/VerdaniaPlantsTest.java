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

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.datenente.cyberente.space.planets.PlanetGround;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class VerdaniaPlantsTest {

    private static final int CHUNK = 16;

    /** A camp needs 7 by 7 blocks inside of its chunk. */
    private static final int CAMP = 7;

    /** Else the station and the camps of missions find no place among them. */
    @Test
    void allPlantsCountAsWild() {
        Set<String> blocks = new HashSet<>(VerdaniaPlants.SMALL);
        Random random = new Random(3);
        for (GlowPlant plant : GlowPlant.values()) {
            for (int run = 0; run < 50; run++)
                blocks.addAll(plant.blocks(random).values());
        }
        for (String block : blocks) {
            Material type = Material.matchMaterial(block.replaceAll("\\[.*", ""));
            assertNotNull(type, block);
            assertTrue(PlanetGround.isLand(type), block);
        }
        for (Material built : List.of(Material.TORCH, Material.WALL_TORCH, Material.LANTERN)) {
            assertFalse(PlanetGround.isLand(built), built.name());
        }
    }

    private record Column(int x, int z) {}

    @ParameterizedTest
    @EnumSource(VerdaniaBiome.class)
    void aCampFindsGroundInMostChunks(VerdaniaBiome biome) {
        GlowPlant plant = biome == VerdaniaBiome.GROVE ? GlowPlant.MUSHROOM : GlowPlant.TREE;
        Random random = new Random(3);
        int free = 0;
        for (int run = 0; run < 400; run++) {
            if (hasRoom(blocked(plant, VerdaniaPlants.count(biome), random))) free++;
        }
        assertTrue(free > 350, biome + ": " + free);
    }

    /** What stands in a chunk, also from its neighbours. */
    private static Set<Column> blocked(GlowPlant plant, int count, Random random) {
        Set<Column> blocked = new HashSet<>();
        for (int index = 0; index < 9 * count; index++) {
            int x = (index % 9 % 3 - 1) * CHUNK + random.nextInt(CHUNK);
            int z = (index % 9 / 3 - 1) * CHUNK + random.nextInt(CHUNK);
            plant.blocks(random).forEach((pos, block) -> {
                // The ground is looked for below leaves
                if (!block.contains("leaves") && !block.contains("vine")) {
                    blocked.add(new Column(x + pos.x(), z + pos.z()));
                }
            });
        }
        return blocked;
    }

    private static boolean hasRoom(Set<Column> blocked) {
        for (int x = 0; x <= CHUNK - CAMP; x++) {
            for (int z = 0; z <= CHUNK - CAMP; z++) {
                if (isFree(blocked, x, z)) return true;
            }
        }
        return false;
    }

    private static boolean isFree(Set<Column> blocked, int fromX, int fromZ) {
        for (int x = fromX; x < fromX + CAMP; x++) {
            for (int z = fromZ; z < fromZ + CAMP; z++) {
                if (blocked.contains(new Column(x, z))) return false;
            }
        }
        return true;
    }
}
