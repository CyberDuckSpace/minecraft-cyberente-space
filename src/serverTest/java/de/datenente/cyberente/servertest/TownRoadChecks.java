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

import de.datenente.cyberente.core.CyberEnteCore;
import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.town.build.TownBlueprint;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.bukkit.Chunk;
import org.bukkit.ChunkSnapshot;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.World.Environment;
import org.bukkit.WorldCreator;
import org.bukkit.plugin.java.JavaPlugin;

/** The road to Quakenburg leads from the station to a gate without a step higher than one block, whatever the landscape is like. */
final class TownRoadChecks {

    private static final NamespacedKey ROAD = new NamespacedKey("cyberente", "quakenburg_road");
    private static final String STATION = "earth_station";
    private static final String TOWN = "quakenburg_town";
    private static final String GENERATOR = "CyberEnte:EARTH";

    private static final Set<Material> SURFACE =
            Set.of(Material.DIRT_PATH, Material.PACKED_MUD, Material.COARSE_DIRT, Material.SPRUCE_SLAB);

    private static final int[][] STEPS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    /** The ground of the station is nowhere wider, and nowhere smaller. */
    private static final int STATION_NEAR = 20;

    private static final int STATION_FAR = 50;

    /** The road ends just outside of the town. */
    private static final int GATE = TownBlueprint.RADIUS + 2;

    /** {@code -PtestSeed}: the first is that of the earth, for each other one there is a world more. */
    private static final List<Long> SEEDS = Arrays.stream(
                    System.getProperty("servertest.seed", "").split(","))
            .map(String::strip)
            .filter(seed -> !seed.isEmpty())
            .map(Long::valueOf)
            .toList();

    private final SpaceServerTest server;
    private final BaseChecks bases;

    TownRoadChecks(SpaceServerTest server, BaseChecks bases) {
        this.server = server;
        this.bases = bases;
    }

    /** The plugin takes a world with its generator for the one it would make itself. */
    static void makeEarth(SpaceServerTest server, String name) throws Exception {
        if (SEEDS.isEmpty() || SpaceServerTest.FOLIA) return;
        make(server, name, SEEDS.getFirst());
        server.onServer(() -> {
            JavaPlugin.getPlugin(CyberEnteCore.class).getWorldsConfig().setWorld(name, Environment.NORMAL, "EARTH");
            return true;
        });
    }

    private static void make(SpaceServerTest server, String name, long seed) throws Exception {
        WorldCreator creator = new WorldCreator(name).seed(seed).generator(GENERATOR);
        isTrue(server.onServer(() -> server.getServer().createWorld(creator)) != null, "no world " + name);
    }

    void otherLandscapes() {
        SEEDS.stream()
                .skip(1)
                .forEach(seed -> this.server.checkMaking("a road leads to the town with the seed " + seed, () -> {
                    String name = "road_" + seed;
                    make(this.server, name, seed);
                    BaseChecks.patiently(() -> this.bases.isDone(name, STATION), "no station");
                    BaseChecks.patiently(() -> this.bases.isDone(name, TOWN), "no town");
                    isLaid(name);
                    this.server.onServer(() -> this.server.getServer().unloadWorld(name, false));
                }));
    }

    void isLaid(String name) throws Exception {
        World world = this.server.onServer(() -> SpaceServerTest.world(name));
        BaseChecks.patiently(
                () -> this.server.onServer(
                        () -> world.getPersistentDataContainer().has(ROAD)),
                "no road");
        Blocks blocks = new Blocks(world);
        int[] town = this.bases.mark(name, TOWN);
        BlockPos start = start(blocks, this.bases.mark(name, STATION), town)
                .orElseThrow(() -> new AssertionError("it does not begin at the station"));
        Set<BlockPos> reached = walk(blocks, start);
        double nearest = reached.stream()
                .mapToDouble(pos -> Math.hypot(pos.x() - town[0], pos.z() - town[2]))
                .min()
                .orElseThrow();
        isTrue(nearest <= GATE, "one gets from " + start + " only so close to the town: " + nearest);
    }

    /** The first piece of road on the straight line from the middle of the station to that of the town. */
    private static Optional<BlockPos> start(Blocks blocks, int[] station, int[] town) throws Exception {
        double dx = town[0] - station[0];
        double dz = town[2] - station[2];
        double length = Math.hypot(dx, dz);
        for (int away = STATION_NEAR; away <= STATION_FAR; away++) {
            int x = station[0] + (int) Math.round(dx / length * away);
            int z = station[2] + (int) Math.round(dz / length * away);
            for (int y = station[1] - 2; y <= station[1] + 2; y++) {
                BlockPos pos = new BlockPos(x, y, z);
                if (blocks.isRoad(pos)) return Optional.of(pos);
            }
        }
        return Optional.empty();
    }

    private static Set<BlockPos> walk(Blocks blocks, BlockPos start) throws Exception {
        Set<BlockPos> reached = new HashSet<>(Set.of(start));
        Deque<BlockPos> open = new ArrayDeque<>(reached);
        while (!open.isEmpty()) {
            BlockPos from = open.remove();
            for (int[] step : STEPS) {
                for (int up = -1; up <= 1; up++) {
                    BlockPos next = new BlockPos(from.x() + step[0], from.y() + up, from.z() + step[1]);
                    if (!reached.contains(next) && blocks.isRoad(next)) {
                        reached.add(next);
                        open.add(next);
                    }
                }
            }
        }
        return reached;
    }

    /** Of the world, a chunk is only asked once. */
    private final class Blocks {

        private final World world;
        private final Map<Long, ChunkSnapshot> chunks = new HashMap<>();

        Blocks(World world) {
            this.world = world;
        }

        /** Something of the road on which somebody can stand. */
        boolean isRoad(BlockPos pos) throws Exception {
            return SURFACE.contains(type(pos))
                    && !type(pos.up(1)).isSolid()
                    && !type(pos.up(2)).isSolid();
        }

        private Material type(BlockPos pos) throws Exception {
            long key = Chunk.getChunkKey(pos.x() >> 4, pos.z() >> 4);
            ChunkSnapshot chunk = this.chunks.get(key);
            if (chunk == null) {
                Location place = new Location(this.world, pos.x(), pos.y(), pos.z());
                TownRoadChecks.this.bases.isProtected(place);
                chunk = TownRoadChecks.this.server.at(
                        place, () -> place.getChunk().getChunkSnapshot());
                this.chunks.put(key, chunk);
            }
            return chunk.getBlockType(pos.x() & 15, pos.y(), pos.z() & 15);
        }
    }
}
