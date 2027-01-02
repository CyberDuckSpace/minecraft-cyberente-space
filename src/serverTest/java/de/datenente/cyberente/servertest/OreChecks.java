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
package de.datenente.cyberente.servertest;

import static de.datenente.cyberente.servertest.ServerTestPlugin.isTrue;

import de.datenente.cyberente.space.ores.PlanetOre;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import org.bukkit.ChunkSnapshot;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;

/** How much ore lies under the ground of the moon and of Mars. */
final class OreChecks {

    /** The chunks that are counted, far away from the stations: this many along both axes. */
    private static final int EDGE = 4;

    private static final int FIRST_CHUNK = 40;

    private static final List<Material> USUAL = List.of(
            Material.COAL_ORE,
            Material.COPPER_ORE,
            Material.IRON_ORE,
            Material.GOLD_ORE,
            Material.REDSTONE_ORE,
            Material.LAPIS_ORE,
            Material.DIAMOND_ORE,
            Material.EMERALD_ORE);

    private final SpaceServerTest test;

    OreChecks(SpaceServerTest test) {
        this.test = test;
    }

    void run() {
        this.test.check("the moon has a lot of ore", () -> hasPlenty("test_moon", PlanetOre.MOON_CRYSTAL, 60));
        this.test.check("Mars has a lot of ore", () -> hasPlenty("test_mars", PlanetOre.MARS_ORE, 60));
    }

    private void hasPlenty(String world, PlanetOre own, double least) throws Exception {
        Map<String, Double> found = perChunk(world, own);
        this.test.getLogger().info("Ores per chunk in " + world + ": " + found);
        for (Material ore : USUAL) isTrue(found.getOrDefault(name(ore), 0.0) > 0, "no " + ore + ": " + found);
        isTrue(found.getOrDefault(own.id(), 0.0) >= least, "too little of its own: " + found);
    }

    /** The one in deepslate counts as the same. */
    private static String name(Material ore) {
        return ore.getKey().getKey().replace("deepslate_", "");
    }

    private Map<String, Double> perChunk(String name, PlanetOre own) throws Exception {
        World world = Objects.requireNonNull(SpaceServerTest.world(name));
        Map<String, Double> found = new TreeMap<>();
        for (int chunk = 0; chunk < EDGE * EDGE; chunk++) {
            Location place = new Location(world, FIRST_CHUNK + chunk % EDGE << 4, 0, FIRST_CHUNK + chunk / EDGE << 4);
            ChunkSnapshot blocks = this.test.at(place, () -> place.getChunk().getChunkSnapshot());
            for (int index = 0; index < 256; index++) {
                for (int y = world.getMinHeight(); y < 160; y++) {
                    Material type = blocks.getBlockType(index & 15, y, index >> 4);
                    boolean isOwn = type == own.material();
                    if (isOwn || type.name().endsWith("_ORE"))
                        found.merge(isOwn ? own.id() : name(type), 1.0 / (EDGE * EDGE), Double::sum);
                }
            }
        }
        return found;
    }
}
