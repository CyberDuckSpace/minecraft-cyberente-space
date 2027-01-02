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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

class TerrainTest {

    static final Terrain STATION = MoonStation.TERRAIN;

    static final int FLOOR = 80;

    @Test
    void theGroundBelowTheStationIsFlat() {
        assertEquals(FLOOR, STATION.height(0, 0, 120, FLOOR));
        assertEquals(FLOOR, STATION.height(StationBlueprint.RADIUS, 0, 40, FLOOR));
    }

    @Test
    void theSlopeRisesOneBlockPerBlock() {
        int radius = StationBlueprint.RADIUS;
        assertEquals(FLOOR + 1, STATION.height(radius + 1, 0, 120, FLOOR));
        assertEquals(FLOOR + 5, STATION.height(0, radius + 5, 120, FLOOR));
        assertEquals(FLOOR - 5, STATION.height(-radius - 5, 0, 40, FLOOR));
        // Natural ground inside the slope stays
        assertEquals(FLOOR + 2, STATION.height(radius + 5, 0, FLOOR + 2, FLOOR));
    }

    @Test
    void onlyTheFlatAreaAndTheSlopeChange() {
        assertTrue(STATION.isAffected(STATION.reach(), 0));
        assertFalse(STATION.isAffected(STATION.reach() + 1, 0));
    }

    @Test
    void theSpawnIsTheFirstSiteAndTheOthersDoNotOverlap() {
        List<StationSite> sites = StationSite.candidates(10, -20);
        assertEquals(new StationSite(10, -20, true), sites.getFirst());
        assertEquals(17, sites.size());
        for (int a = 0; a < sites.size(); a++) {
            for (int b = a + 1; b < sites.size(); b++) {
                int dx = sites.get(a).x() - sites.get(b).x();
                int dz = sites.get(a).z() - sites.get(b).z();
                assertTrue(Math.hypot(dx, dz) > 2 * STATION.reach(), a + " " + b);
            }
        }
    }

    @Test
    void aSiteCoversAllItsChunks() {
        StationSite site = new StationSite(0, 0, true);
        assertTrue(site.chunks(STATION).contains(new StationSite.ChunkPos(-STATION.reach() >> 4, 0)));
        assertTrue(site.chunks(STATION).contains(new StationSite.ChunkPos(0, STATION.reach() >> 4)));
        assertEquals(64, site.chunks(STATION).size());
    }

    /** The pad stands beside the station, whose own blocks are all in its flat area. */
    @Test
    void thePadBesideTheStationTouchesNoneOfItsBlocks() {
        List<StationSite> sites = LandingPads.besides(new StationSite(10, -20, true), false);
        assertEquals(new StationSite(10 + STATION.reach() + PadBlueprint.PAD_RADIUS, -20, false), sites.getFirst());
        for (StationSite site : sites) {
            double distance = Math.hypot(site.x() - 10, site.z() + 20);
            assertTrue(distance > StationBlueprint.RADIUS + LandingPads.MOON_TERRAIN.reach(), site.toString());
        }
    }

    @Test
    void onlyNaturalGroundMayBeReplaced() {
        assertTrue(LandingPads.MARS_TERRAIN.natural().test(Material.RED_SANDSTONE));
        assertFalse(LandingPads.MARS_TERRAIN.natural().test(Material.OAK_PLANKS));
        assertFalse(LandingPads.MOON_TERRAIN.natural().test(Material.OAK_PLANKS));
    }
}
