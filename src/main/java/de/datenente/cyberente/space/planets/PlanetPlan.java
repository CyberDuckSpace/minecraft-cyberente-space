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

import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.missions.Planet;
import de.datenente.cyberente.space.moon.station.StationChunks;
import de.datenente.cyberente.space.moon.station.StationSite;
import de.datenente.cyberente.space.moon.station.Terrain;
import de.datenente.cyberente.space.verdania.VerdaniaGenerator;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.World.Environment;
import org.bukkit.generator.BiomeProvider;
import org.bukkit.generator.ChunkGenerator;

/**
 * Everything that makes a planet with a world of its own and one station. Another one needs a constant in {@link Planet} with its
 * switch, a blueprint and an entry in {@link #all}: warp, bases, shop, storage, guards and ships follow from that. A leader is one
 * more constant in {@code Leader}, goods are in {@code shop.json}.
 *
 * @param generator its landscape, see {@link PlanetGenerator}
 * @param icon of its warp
 */
record PlanetPlan(
        Planet planet,
        Environment environment,
        ChunkGenerator generator,
        Material icon,
        PlanetBase base,
        Siting siting) {

    /** Any height at which the biome is the one of the surface. */
    private static final int BIOME_HEIGHT = 70;

    /** South of the towers with the crystals, which stand in a ring of 47 blocks around the portal. */
    static final StationSite END_SITE = new StationSite(0, 68, true);

    /** The calm place without trees, see {@link VerdaniaGenerator}. */
    private static final StationSite VERDANIA_SITE = new StationSite(0, 0, true);

    private static final int EARTH_SLOPE = 8;
    private static final int END_SLOPE = 3;

    /** In the order in which the worlds are made. */
    static List<PlanetPlan> all(TaskScheduler scheduler) {
        StationChunks chunks = new StationChunks(scheduler);
        return List.of(
                plan(
                        Planet.EARTH,
                        Environment.NORMAL,
                        Material.GRASS_BLOCK,
                        EarthBase.create(),
                        new OpenSiting(chunks, earthGround(), world -> plains(world, scheduler))),
                plan(
                        Planet.NETHER,
                        Environment.NETHER,
                        Material.NETHER_BRICKS,
                        NetherBase.create(),
                        new CaveSiting(chunks, NetherBase.HALF + 1, NetherBase.TOWER_TOP, Material.NETHER_BRICKS)),
                plan(
                        Planet.END,
                        Environment.THE_END,
                        Material.PURPUR_BLOCK,
                        EndBase.create(),
                        new OpenSiting(
                                chunks, endGround(), world -> CompletableFuture.completedFuture(List.of(END_SITE)))),
                new PlanetPlan(
                        Planet.VERDANIA,
                        Environment.NORMAL,
                        new VerdaniaGenerator(Planet.VERDANIA.name()),
                        Material.SHROOMLIGHT,
                        VerdaniaBase.create(),
                        new OpenSiting(
                                chunks,
                                verdaniaGround(),
                                world -> CompletableFuture.completedFuture(List.of(VERDANIA_SITE)))));
    }

    private static PlanetPlan plan(
            Planet planet, Environment environment, Material icon, PlanetBase base, Siting siting) {
        return new PlanetPlan(planet, environment, new PlanetGenerator(planet.name()), icon, base, siting);
    }

    static Terrain earthGround() {
        return new Terrain(EarthBase.GROUND, EARTH_SLOPE, PlanetGround::isWild, Material.DIRT, PlanetGround::isOpen);
    }

    static Terrain verdaniaGround() {
        return new Terrain(VerdaniaBase.GROUND, EARTH_SLOPE, PlanetGround::isWild, Material.DIRT, PlanetGround::isOpen);
    }

    /** The slope is short: the towers of the dragon stand close by. */
    static Terrain endGround() {
        return new Terrain(EndBase.GROUND, END_SLOPE, PlanetGround::isWild, Material.END_STONE, PlanetGround::isOpen);
    }

    /** The biomes are calculated, which takes a moment. */
    private static CompletableFuture<List<StationSite>> plains(World world, TaskScheduler scheduler) {
        BiomeProvider biomes = world.vanillaBiomeProvider();
        return CompletableFuture.supplyAsync(
                () -> PlainsSearch.search((x, z) ->
                        biomes.getBiome(world, x, BIOME_HEIGHT, z).getKey().getKey()),
                scheduler::runAsync);
    }

    /** The switch of the planet. */
    Feature feature() {
        return this.planet.feature();
    }

    /** The name of its world. */
    String world() {
        return this.planet.id();
    }

    /** Never change it: the worlds remember their station under this name. */
    String mark() {
        return this.planet.id() + "_station";
    }
}
