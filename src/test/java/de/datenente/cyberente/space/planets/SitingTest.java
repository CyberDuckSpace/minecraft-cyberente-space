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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.space.moon.station.Area;
import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.moon.station.StationChunks;
import de.datenente.cyberente.space.moon.station.StationSite;
import de.datenente.cyberente.space.moon.station.StationSite.ChunkPos;
import de.datenente.cyberente.space.moon.station.StationSurvey;
import de.datenente.cyberente.space.moon.station.Terrain;
import de.datenente.cyberente.space.planets.Siting.Place;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import org.bukkit.ChunkSnapshot;
import org.bukkit.Material;
import org.bukkit.World;
import org.junit.jupiter.api.Test;

/** Where the stations are put. */
class SitingTest {

    private static final int HEIGHT = 128;

    private final World world = mock();
    private final StationChunks chunks = mock();

    private interface Land {
        Material at(int x, int y, int z);
    }

    /** Asked for each block: a mock would take minutes. */
    private static ChunkSnapshot chunk(ChunkPos pos, Land land) {
        return (ChunkSnapshot) Proxy.newProxyInstance(
                SitingTest.class.getClassLoader(), new Class<?>[] {ChunkSnapshot.class}, (proxy, method, args) -> {
                    if (!method.getName().equals("getBlockType")) throw new AssertionError(method);
                    return land.at((pos.x() << 4) + (int) args[0], (int) args[1], (pos.z() << 4) + (int) args[2]);
                });
    }

    private static StationSurvey survey(StationSite site, Terrain terrain, Land land) {
        Map<ChunkPos, ChunkSnapshot> snapshots = new HashMap<>();
        for (ChunkPos pos : site.chunks(terrain)) {
            snapshots.put(pos, chunk(pos, land));
        }
        return new StationSurvey(site, terrain, snapshots, 0, HEIGHT);
    }

    private void land(Land land) {
        when(this.chunks.survey(any(), any(), any()))
                .thenAnswer(call ->
                        CompletableFuture.completedFuture(survey(call.getArgument(1), call.getArgument(2), land)));
    }

    private Place open(Terrain terrain, StationSite... sites) {
        OpenSiting siting =
                new OpenSiting(this.chunks, terrain, any -> CompletableFuture.completedFuture(List.of(sites)));
        return siting.find(this.world).join().orElseThrow();
    }

    @Test
    void aStationIsNotPutOnAMountainOrAVillage() {
        StationSite mountain = new StationSite(0, 0, true);
        StationSite village = new StationSite(400, 0, false);
        StationSite plain = new StationSite(800, 0, false);
        land((x, y, z) -> {
            if (x > 200 && x < 600 && y == 65 && x % 3 == 0) return Material.OAK_PLANKS;
            int ground = x < 200 ? 64 + Math.abs(x) : 64;
            // Trees are no ground
            if (y > ground && y < ground + 5 && x % 7 == 0) return Material.OAK_LEAVES;
            return y <= ground ? Material.STONE : Material.AIR;
        });
        assertEquals(new Place(plain, 64), open(PlanetPlan.earthGround(), mountain, village, plain));
        assertEquals(mountain, open(PlanetPlan.earthGround(), mountain, village).site(), "better than none");
    }

    /** The island ends in the nothing: there are no columns to its bottom. */
    @Test
    void theIslandOfTheEndIsLevelled() {
        land((x, y, z) -> Math.hypot(x, z) < 90 && y > 40 && y <= 60 ? Material.END_STONE : Material.AIR);
        assertEquals(new Place(PlanetPlan.END_SITE, 60), open(PlanetPlan.endGround(), PlanetPlan.END_SITE));
    }

    @Test
    void theCastleStandsWhereThereIsRoom() {
        land((x, y, z) -> {
            if (y < 32) return y < 20 ? Material.NETHERRACK : Material.LAVA;
            return y > 40 && y < 70 && x > -40 && x < 40 ? Material.AIR : Material.NETHERRACK;
        });
        CaveSiting siting =
                new CaveSiting(this.chunks, NetherBase.HALF + 1, NetherBase.TOWER_TOP, Material.NETHER_BRICKS);
        Place place = siting.find(this.world).join().orElseThrow();
        assertEquals(new StationSite(0, 0, true), place.site());
        assertTrue(place.floor() > 40 && place.floor() + NetherBase.TOWER_TOP < 72, place.toString());
    }

    @Test
    void theCastleHasPillarsThroughTheLava() {
        Land land = (x, y, z) -> y < 20 ? Material.NETHERRACK : y < 32 ? Material.LAVA : Material.AIR;
        CaveSiting siting = new CaveSiting(this.chunks, 14, 14, Material.NETHER_BRICKS);
        Terrain terrain = new Terrain(
                Area.rectangle(new BlockPos(-14, 0, -14), new BlockPos(14, 0, 14)),
                0,
                PlanetGround::isWild,
                Material.NETHER_BRICKS,
                PlanetGround::isOpen);
        Map<BlockPos, Material> pillars = siting.pillars(survey(new StationSite(0, 0, true), terrain, land), 50, 0);
        assertEquals(20, pillars.keySet().stream().mapToInt(BlockPos::y).min().orElseThrow());
        assertEquals(49, pillars.keySet().stream().mapToInt(BlockPos::y).max().orElseThrow());
        assertEquals(
                30,
                pillars.keySet().stream()
                        .filter(pos -> pos.x() == -14 && pos.z() == -14)
                        .count());
    }
}
