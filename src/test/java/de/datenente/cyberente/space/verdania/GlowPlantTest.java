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
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.planets.PlanetGround;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import org.bukkit.Material;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class GlowPlantTest {

    private static final Set<String> LIGHTS = Set.of("shroomlight", "verdant_froglight", "pearlescent_froglight");

    /** Vines hold on to these. */
    private static final Set<String> VINES = Set.of("cave_vines", "cave_vines_plant");

    private static String name(String block) {
        return block.split("\\[")[0];
    }

    @ParameterizedTest
    @EnumSource(GlowPlant.class)
    void everyOneStandsGlowsAndFitsIntoTheChunksAround(GlowPlant plant) {
        for (int seed = 0; seed < 200; seed++) {
            Map<BlockPos, String> blocks = plant.blocks(new Random(seed));
            assertTrue(blocks.containsKey(new BlockPos(0, GlowPlant.ROOT, 0)));
            assertTrue(blocks.values().stream().map(GlowPlantTest::name).anyMatch(LIGHTS::contains));
            for (BlockPos pos : blocks.keySet()) {
                assertTrue(Math.abs(pos.x()) <= GlowPlant.CROWN && Math.abs(pos.z()) <= GlowPlant.CROWN);
            }
        }
    }

    @ParameterizedTest
    @EnumSource(GlowPlant.class)
    void vinesHangFromAFullBlockAboveTheGround(GlowPlant plant) {
        for (int seed = 0; seed < 200; seed++) {
            Map<BlockPos, String> blocks = plant.blocks(new Random(seed));
            blocks.forEach((pos, block) -> {
                if (!VINES.contains(name(block))) return;
                String above = name(blocks.getOrDefault(pos.up(1), "air"));
                assertTrue(LIGHTS.contains(above) || above.equals("cave_vines_plant"), pos + " below " + above);
                assertTrue(pos.y() > 0, pos.toString());
            });
        }
    }

    /** Otherwise missions would take a tree for a house, or for ground to stand on. */
    @ParameterizedTest
    @EnumSource(GlowPlant.class)
    void nothingOfItCountsAsBuiltOrAsGround(GlowPlant plant) {
        Set<String> names = new HashSet<>();
        for (int seed = 0; seed < 50; seed++) {
            plant.blocks(new Random(seed)).values().forEach(block -> names.add(name(block)));
        }
        for (String name : List.copyOf(names)) {
            Material type = Material.matchMaterial(name);
            assertTrue(PlanetGround.isLand(type), name);
            assertFalse(PlanetGround.isSurface(type), name);
        }
    }
}
