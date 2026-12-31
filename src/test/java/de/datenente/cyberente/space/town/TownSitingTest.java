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

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.moon.station.StationSite;
import de.datenente.cyberente.space.planets.Siting.Place;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.ChunkSnapshot;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.WorldBorder;
import org.bukkit.block.data.BlockData;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

/** Where the town goes, and above all where it does not. */
class TownSitingTest {

    private static final StationSite STATION = new StationSite(96, -192, true);

    /** The zone of the station goes this far: its landing pads and the margin. */
    private static final int STATION_REACH = 72;

    private static final int GROUND = 70;

    private interface Land {
        Material at(int x, int y, int z);
    }

    private interface Visits {
        long ticks(int x, int z);
    }

    private final World world = mock();
    private final TaskScheduler scheduler = mock();

    private Land land = (x, y, z) -> y > GROUND ? Material.AIR : y == GROUND ? Material.GRASS_BLOCK : Material.STONE;
    private Visits visits = (x, z) -> 0;

    @BeforeEach
    void aWorldThatHappensAtOnce() {
        when(this.scheduler.runAsync(any())).thenAnswer(call -> run(call.getArgument(0)));
        when(this.scheduler.runAt(any(), any())).thenAnswer(call -> run(call.getArgument(1)));
        when(this.scheduler.runAtLater(any(), any(), anyLong())).thenAnswer(call -> run(call.getArgument(1)));
        when(this.world.getUID()).thenReturn(new UUID(1, 2));
        when(this.world.getMinHeight()).thenReturn(0);
        when(this.world.getMaxHeight()).thenReturn(128);
        WorldBorder border = mock();
        when(border.isInside(any(Location.class))).thenReturn(true);
        when(this.world.getWorldBorder()).thenReturn(border);
        when(this.world.isChunkGenerated(anyInt(), anyInt())).thenReturn(true);
        when(this.world.getChunkAtAsync(anyInt(), anyInt(), anyBoolean()))
                .thenAnswer(call -> CompletableFuture.completedFuture(chunk(call.getArgument(0), call.getArgument(1))));
    }

    private static Object run(Runnable task) {
        task.run();
        return null;
    }

    private Chunk chunk(int x, int z) {
        return (Chunk) Proxy.newProxyInstance(
                getClass().getClassLoader(),
                new Class<?>[] {Chunk.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getX" -> x;
                    case "getZ" -> z;
                    case "getInhabitedTime" -> this.visits.ticks(x << 4, z << 4);
                    case "getChunkSnapshot" -> snapshot(x, z);
                    default -> throw new AssertionError(method);
                });
    }

    private ChunkSnapshot snapshot(int x, int z) {
        Land now = this.land;
        return (ChunkSnapshot) Proxy.newProxyInstance(
                getClass().getClassLoader(),
                new Class<?>[] {ChunkSnapshot.class},
                (proxy, method, args) -> now.at((x << 4) + (int) args[0], (int) args[1], (z << 4) + (int) args[2]));
    }

    private TownSiting siting() {
        return new TownSiting(
                this.scheduler,
                any -> Optional.of(STATION),
                (place, range) ->
                        Math.hypot(place.getX() - STATION.x(), place.getZ() - STATION.z()) < STATION_REACH + range,
                any -> (x, z) -> "plains");
    }

    private Optional<Place> find() {
        return siting().find(this.world).join();
    }

    private static double distance(StationSite one, StationSite other) {
        return Math.hypot(one.x() - other.x(), one.z() - other.z());
    }

    @Test
    void theTownIsOutsideOfTheZoneOfTheStation() {
        List<StationSite> sites = TownSearch.around(STATION);
        for (StationSite site : sites) {
            assertTrue(distance(site, STATION) >= STATION_REACH + TownSearch.REACH, site.toString());
            assertFalse(site.atSpawn(), "the station is at the spawn");
        }
        Place place = find().orElseThrow();
        assertEquals(GROUND, place.floor());
        assertEquals(136, distance(place.site(), STATION), 1, "the nearest");
    }

    @Test
    void waterAndMountainsAreNoPlace() {
        List<StationSite> sites = TownSearch.around(STATION);
        List<StationSite> found =
                TownSearch.fitting(sites, (x, z) -> x < 0 ? "river" : x > 300 ? "plains" : "windswept_hills");
        assertFalse(found.isEmpty());
        found.forEach(site -> assertTrue(site.x() - TownSearch.REACH > 300, site.toString()));
        assertTrue(TownSearch.fitting(sites, (x, z) -> "deep_ocean").isEmpty());
    }

    @Test
    void flatLandComesBeforeForests() {
        StationSite forest = new StationSite(0, 0, false);
        StationSite plains = new StationSite(1000, 0, false);
        assertEquals(
                List.of(plains, forest),
                TownSearch.fitting(List.of(forest, plains), (x, z) -> x < 500 ? "forest" : "plains"));
    }

    /** One block is enough, at any height and in a cellar. */
    @Test
    void whereSomethingIsBuiltThereIsNoTown() {
        Land wild = this.land;
        for (Material built : List.of(
                Material.CRAFTING_TABLE,
                Material.IRON_BLOCK,
                Material.STRIPPED_OAK_LOG,
                Material.OAK_SIGN,
                Material.RAIL,
                Material.QUARTZ_BLOCK,
                Material.TORCH,
                Material.FARMLAND,
                Material.WHEAT,
                Material.COPPER_BLOCK)) {
            for (int height : new int[] {GROUND - 4, GROUND + 1, GROUND + 40}) {
                // In every place there could be, one block in every tenth column of both directions
                this.land = (x, y, z) -> y == height && x % 32 == 0 && z % 32 == 0 ? built : wild.at(x, y, z);
                assertTrue(find().isEmpty(), built + " at " + height);
            }
        }
    }

    @Test
    void whereSomebodyHasLivedThereIsNoTown() {
        this.visits = (x, z) -> LonelyPlaces.MAX_VISITED_TICKS + 1;
        assertTrue(find().isEmpty());
        verify(this.world, never()).getChunkAtAsync(anyInt(), anyInt());
        this.visits = (x, z) -> LonelyPlaces.MAX_VISITED_TICKS;
        assertTrue(find().isPresent(), "somebody has only walked by");
        // East of the station are huts of dirt
        this.visits = (x, z) -> x > STATION.x() - 40 ? 72_000 : 0;
        assertTrue(find().orElseThrow().site().x() + TownSearch.REACH < STATION.x() - 24);
    }

    /** They count as never visited, and nothing is made for the question. */
    @Test
    void newChunksAreNotMadeToAskForVisits() {
        when(this.world.isChunkGenerated(anyInt(), anyInt())).thenReturn(false);
        List<StationSite> sites = List.of(new StationSite(0, 0, false));
        assertEquals(
                sites,
                new LonelyPlaces(this.scheduler).first(this.world, sites, 5).join());
        verify(this.world, never()).getChunkAtAsync(anyInt(), anyInt(), anyBoolean());
    }

    @Test
    void whoBuildsAfterTheSearchStopsTheTown() {
        TownSiting siting = siting();
        Place place = siting.find(this.world).join().orElseThrow();
        Land wild = this.land;
        this.land = (x, y, z) ->
                y == GROUND + 1 && x == place.site().x() && z == place.site().z()
                        ? Material.OAK_PLANKS
                        : wild.at(x, y, z);
        assertThrows(
                CompletionException.class,
                () -> siting.plan(this.world, place, Map.of()).join());
    }

    /** Its own blocks are there after a restart. */
    @Test
    void anUnfinishedTownGoesOn() {
        this.land = (x, y, z) -> y > GROUND ? Material.AIR : Material.OAK_PLANKS;
        Place place = new Place(new StationSite(400, 0, false), GROUND);
        try (MockedStatic<Bukkit> server = mockStatic(Bukkit.class)) {
            server.when(() -> Bukkit.createBlockData(any(Material.class))).thenReturn(mock(BlockData.class));
            assertDoesNotThrow(() -> siting().plan(this.world, place, Map.of()).join());
        }
    }
}
