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
package de.datenente.cyberente.space.lobby;

import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.moon.station.BlockPos;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Biome;
import org.bukkit.block.data.BlockData;
import org.bukkit.generator.BiomeProvider;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.generator.WorldInfo;
import org.jetbrains.annotations.NotNull;

/**
 * The lobby: an empty world with the station of {@link LobbyBlueprint} around 0/0. Every chunk gets its part of the
 * blueprint while it is generated, so nothing has to be built later. The game adds nothing: no terrain, caves,
 * structures or mobs.
 */
public class LobbyGenerator extends ChunkGenerator {

    /** Of the type in {@code worlds.json} and {@code bukkit.yml}. */
    public static final String TYPE = "SPACE_STATION";

    /** The same up to 2.10. */
    public static final String OLD_TYPE = "LOBBY";

    /** Height of the floor in the world. */
    static final int FLOOR_Y = 100;

    /** The biome of the datapack: black sky with stars, no mobs. Its name is saved in every chunk, so it stays. */
    static final NamespacedKey BIOME = SpaceKeys.of("lobby");

    private static final int CHUNK_BITS = 4;
    private static final int CHUNK_MASK = 15;

    /** The blocks of the blueprint by chunk. */
    private static final Map<Long, List<Map.Entry<BlockPos, String>>> CHUNKS =
            LobbyBlueprint.create().entrySet().stream()
                    .collect(Collectors.groupingBy(block -> chunkKey(
                            block.getKey().x() >> CHUNK_BITS, block.getKey().z() >> CHUNK_BITS)));

    private final Function<String, BlockData> parser;

    /** Chunks are generated on several threads. */
    private final Map<String, BlockData> parsed = new ConcurrentHashMap<>();

    /** Worlds whose outer ring is finished. */
    private final Set<UUID> withOuterDocks = ConcurrentHashMap.newKeySet();

    public LobbyGenerator() {
        this(Bukkit::createBlockData);
    }

    /** @param parser makes a block of its block data string; the server does that */
    LobbyGenerator(Function<String, BlockData> parser) {
        this.parser = parser;
    }

    /** Whether the world is a lobby. */
    public static boolean isLobby(World world) {
        return world.getGenerator() instanceof LobbyGenerator;
    }

    /**
     * The landing places of a lobby, the best one first: standing in the middle of each dock. Those of the outer ring come last, as
     * the way from there is longer. From any thread.
     */
    public static List<Location> docks(World world) {
        Stream<BlockPos> docks =
                LobbyBlueprint.DOCKS.stream().map(dock -> dock.center().up(1));
        if (world.getGenerator() instanceof LobbyGenerator lobby && lobby.hasOuterDocks(world)) {
            docks = Stream.concat(docks, OuterRingBlueprint.docks().stream());
        }
        return docks.map(dock -> standing(world, dock)).toList();
    }

    boolean hasOuterDocks(World world) {
        return this.withOuterDocks.contains(world.getUID());
    }

    /** From now on ships also land on the outer ring of this lobby. */
    static void openOuterDocks(World world) {
        if (world.getGenerator() instanceof LobbyGenerator lobby) lobby.withOuterDocks.add(world.getUID());
    }

    /** Where the shopkeeper of a lobby stands. */
    public static Location shopPlace(World world) {
        return standing(world, LobbyBlueprint.SHOP, LobbyBlueprint.SHOP_YAW);
    }

    /** Where the one who buys from players stands in a lobby. */
    public static Location buyerPlace(World world) {
        return standing(world, LobbyBlueprint.BUYER, LobbyBlueprint.BUYER_YAW);
    }

    /** Where the one who sells flags can stand in a lobby, the best place first, looking at the spawn. */
    public static List<Location> flagShopPlaces(World world) {
        return facingSpawn(world, LobbyBlueprint.FLAG_SHOP);
    }

    static List<Location> facingSpawn(World world, List<BlockPos> places) {
        Location spawn = standing(world, LobbyBlueprint.SPAWN);
        return places.stream()
                .map(feet -> standing(world, feet))
                .map(place -> place.setDirection(spawn.toVector().subtract(place.toVector())))
                .toList();
    }

    /** Where the mission leader of a lobby stands. */
    public static Location leaderPlace(World world) {
        return standing(world, LobbyBlueprint.LEADER, LobbyBlueprint.LEADER_YAW);
    }

    private static Location standing(World world, BlockPos feet, float yaw) {
        Location place = standing(world, feet);
        place.setYaw(yaw);
        return place;
    }

    /** In the middle of a block of the blueprint. */
    static Location standing(World world, BlockPos feet) {
        return new Location(world, feet.x() + 0.5, FLOOR_Y + feet.y(), feet.z() + 0.5);
    }

    private static long chunkKey(int chunkX, int chunkZ) {
        return ((long) chunkX << Integer.SIZE) | (chunkZ & 0xFFFFFFFFL);
    }

    @Override
    public void generateSurface(
            @NotNull WorldInfo worldInfo,
            @NotNull Random random,
            int chunkX,
            int chunkZ,
            @NotNull ChunkData chunkData) {
        for (Map.Entry<BlockPos, String> block : CHUNKS.getOrDefault(chunkKey(chunkX, chunkZ), List.of())) {
            BlockPos pos = block.getKey();
            chunkData.setBlock(
                    pos.x() & CHUNK_MASK,
                    FLOOR_Y + pos.y(),
                    pos.z() & CHUNK_MASK,
                    this.parsed.computeIfAbsent(block.getValue(), this.parser));
        }
    }

    /** The middle of the hub. */
    @Override
    public @NotNull Location getFixedSpawnLocation(@NotNull World world, @NotNull Random random) {
        return standing(world, LobbyBlueprint.SPAWN);
    }

    @Override
    public @NotNull BiomeProvider getDefaultBiomeProvider(@NotNull WorldInfo worldInfo) {
        Biome registered =
                RegistryAccess.registryAccess().getRegistry(RegistryKey.BIOME).get(BIOME);
        // Without the datapack: the empty biome of the game, with its sky
        Biome biome = registered == null ? Biome.THE_VOID : registered;
        return new BiomeProvider() {
            @Override
            public @NotNull Biome getBiome(@NotNull WorldInfo info, int x, int y, int z) {
                return biome;
            }

            @Override
            public @NotNull List<Biome> getBiomes(@NotNull WorldInfo info) {
                return List.of(biome);
            }
        };
    }
}
