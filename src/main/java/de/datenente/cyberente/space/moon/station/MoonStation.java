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

import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.moon.laser.LaserPos;
import de.datenente.cyberente.space.moon.laser.MoonLasers;
import de.datenente.cyberente.space.moon.station.StationChunks.Placement;
import de.datenente.cyberente.space.moon.station.StationMarker.Entry;
import de.datenente.cyberente.space.moon.station.StationSite.ChunkPos;
import de.datenente.cyberente.space.moon.terrain.MoonGenerator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;
import org.bukkit.block.data.BlockData;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.WorldLoadEvent;
import org.bukkit.inventory.ItemStack;

/**
 * Builds the space station once in every moon world, also in worlds from before 3.9.8: at the world spawn, or next to
 * it if players have built there (their blocks are never replaced). See {@link StationBlueprint} for the layout.
 *
 * <p>Order: snapshots of the chunks (region threads), survey and plan (async), marker (global region), blocks (region
 * threads), marker again. A restart in between continues with the marked site.
 */
public final class MoonStation implements Listener {

    /** The world and its spawn are ready by then. */
    private static final long START_DELAY_TICKS = 100L;

    /** The flat ground below the station and the slope around it. */
    static final Terrain TERRAIN = Terrain.moon(StationBlueprint.RADIUS, 12);

    /** From the middle of the hub to the middle of the garage, southwards. */
    public static final int GARAGE_DISTANCE = StationBlueprint.ROOM_DISTANCE;

    /** Without a landing pad UFOs land this far from the hub: outside of the station and its flattened ground. */
    private static final int LANDING_DISTANCE = TERRAIN.reach() + 12;

    private final Logger logger;
    private final TaskScheduler scheduler;
    private final StationMarker marker;
    private final StationChunks chunks;
    private final MoonLasers lasers;

    /** Whether new stations are built at the moment. */
    private final BooleanSupplier enabled;

    /** Worlds whose station is being planned or built. */
    private final Set<UUID> working = ConcurrentHashMap.newKeySet();

    private final List<Consumer<World>> readyListeners = new CopyOnWriteArrayList<>();

    public MoonStation(Logger logger, TaskScheduler scheduler, MoonLasers lasers, BooleanSupplier enabled) {
        this.enabled = enabled;
        this.lasers = lasers;
        this.logger = logger;
        this.scheduler = scheduler;
        this.marker = new StationMarker("moon_station");
        this.chunks = new StationChunks(scheduler);
    }

    /**
     * A free place next to the station of a world, for UFOs without a pad; empty before the station is planned. On the global
     * region.
     */
    public Optional<Location> landingPlace(World world) {
        return this.marker.read(world).map(entry -> {
            StationSite site = entry.site();
            return new Location(world, site.x() + LANDING_DISTANCE + 0.5, entry.floor(), site.z() + 0.5);
        });
    }

    /** The rooms of finished stations. */
    public void addRooms(StationRooms rooms) {
        rooms.add(world -> this.marker
                .read(world)
                .filter(Entry::done)
                .map(entry -> new StationRooms.Rooms(entry.site(), entry.floor(), StationRooms.moonStation(entry))));
    }

    /** Players must not take finished stations apart. */
    public void protect(StationZone zone) {
        Map<BlockPos, String> station = StationBlueprint.create();
        Map<BlockPos, Material> blocks = StationZone.solid(station);
        Map<BlockPos, Material> before = StationZone.solid(StationBlueprint.create(false));
        Map<BlockPos, Material> crops = StationZone.crops(station);
        zone.add(world -> this.marker.read(world).filter(Entry::done).stream()
                .map(entry -> new StationZone.Building(
                        entry.site(), entry.floor(), entry.hasStorageRoom() ? blocks : before, crops)));
    }

    /** On the global region. */
    Optional<Entry> entry(World world) {
        return this.marker.read(world);
    }

    /** The site of the station of a world. On the global region. */
    Optional<StationSite> site(World world) {
        return this.marker.read(world).map(Entry::site);
    }

    /** The middle of the finished station of a world. On the global region. */
    public Optional<Location> center(World world) {
        return this.marker.read(world).filter(Entry::done).map(entry -> location(world, entry, StationBlueprint.SPAWN));
    }

    /** Where the mission leader stands; empty until the station is finished. On the global region. */
    public Optional<Location> leaderPlace(World world) {
        return personPlace(world, StationBlueprint.LEADER, StationBlueprint.LEADER_YAW);
    }

    /** Where the shopkeeper stands; empty until the station is finished. On the global region. */
    public Optional<Location> shopPlace(World world) {
        return personPlace(world, StationBlueprint.SHOP, StationBlueprint.SHOP_YAW);
    }

    /** Where the one who buys from players stands; empty until the station is finished. On the global region. */
    public Optional<Location> buyerPlace(World world) {
        return personPlace(world, StationBlueprint.BUYER, StationBlueprint.BUYER_YAW);
    }

    private Optional<Location> personPlace(World world, BlockPos feet, float yaw) {
        return this.marker.read(world).filter(Entry::done).map(entry -> {
            Location place = location(world, entry, feet);
            place.setYaw(yaw);
            return place;
        });
    }

    /** Runs {@code listener} on the global region for each world whose station is finished, also after a restart. */
    public void onReady(Consumer<World> listener) {
        this.readyListeners.add(listener);
    }

    private void ready(World world) {
        this.readyListeners.forEach(listener -> listener.accept(world));
    }

    @EventHandler
    public void onWorldLoad(WorldLoadEvent event) {
        World world = event.getWorld();
        if (!(world.getGenerator() instanceof MoonGenerator)) return;
        this.scheduler.runGlobalLater(() -> start(world), START_DELAY_TICKS);
    }

    /** Stations were switched on: moon worlds that are already loaded get theirs. On the global region. */
    public void buildMissing() {
        Bukkit.getWorlds().stream()
                .filter(world -> world.getGenerator() instanceof MoonGenerator)
                .forEach(this::start);
    }

    /** On the global region. */
    private void start(World world) {
        // Unloaded or deleted in the meantime
        if (Bukkit.getWorld(world.getUID()) == null) return;
        Entry entry = this.marker.read(world).orElse(null);
        if (entry != null && entry.done()) {
            ready(world);
            return;
        }
        if (!this.enabled.getAsBoolean()) return;

        Map<BlockPos, BlockData> station;
        try {
            station = parse(StationBlueprint.create());
        } catch (IllegalArgumentException ex) {
            this.logger.log(Level.SEVERE, "The moon station has an invalid block, nothing was built", ex);
            return;
        }
        if (!this.working.add(world.getUID())) return;
        if (entry != null) {
            resume(world, station, entry);
            return;
        }
        Location spawn = world.getSpawnLocation();
        search(world, station, StationSite.candidates(spawn.getBlockX(), spawn.getBlockZ()), 0);
    }

    /** All block data at once, so an invalid block is found before anything changes. */
    public static Map<BlockPos, BlockData> parse(Map<BlockPos, String> blueprint) {
        Map<String, BlockData> parsed = new HashMap<>();
        Map<BlockPos, BlockData> station = new HashMap<>();
        blueprint.forEach((pos, block) -> station.put(pos, parsed.computeIfAbsent(block, Bukkit::createBlockData)));
        return station;
    }

    // region Site
    /** Takes the first site without player blocks, one after the other. */
    private void search(World world, Map<BlockPos, BlockData> station, List<StationSite> sites, int index) {
        if (index >= sites.size()) {
            this.working.remove(world.getUID());
            this.logger.warning("No free place for the moon station in world " + world.getName()
                    + ": there are player-built blocks at the spawn and at all alternative sites");
            return;
        }
        StationSite site = sites.get(index);
        survey(world, site, survey -> {
            OptionalInt floor = survey.freeFloor();
            if (floor.isEmpty()) {
                search(world, station, sites, index + 1);
                return;
            }
            Entry entry = new Entry(site, floor.getAsInt(), false);
            Map<ChunkPos, List<Placement>> plan = survey.placements(entry.floor(), station);
            this.scheduler.runGlobal(() -> {
                this.marker.write(world, entry);
                build(world, plan, entry);
            });
        });
    }

    /** Goes on after a restart; the blocks there are the unfinished station, so they are not checked. */
    private void resume(World world, Map<BlockPos, BlockData> station, Entry entry) {
        survey(world, entry.site(), survey -> {
            Map<ChunkPos, List<Placement>> plan = survey.placements(entry.floor(), station);
            this.scheduler.runGlobal(() -> build(world, plan, entry));
        });
    }

    /** Hands the surveyed site to {@code next} on an async thread. */
    private void survey(World world, StationSite site, Consumer<StationSurvey> next) {
        int minHeight = world.getMinHeight();
        int maxHeight = world.getMaxHeight();
        this.chunks.snapshots(world, site.chunks(TERRAIN)).whenComplete((snapshots, error) -> {
            if (error != null) {
                failed(world, error);
                return;
            }
            this.scheduler.runAsync(() -> {
                try {
                    next.accept(new StationSurvey(site, TERRAIN, snapshots, minHeight, maxHeight));
                } catch (RuntimeException ex) {
                    failed(world, ex);
                }
            });
        });
    }
    // endregion

    // region Building
    private void build(World world, Map<ChunkPos, List<Placement>> plan, Entry entry) {
        this.logger.info("Building the moon station in world " + world.getName() + " at " + coordinates(entry));
        BlockPos chest = place(entry, StationBlueprint.STARTER_CHEST);
        BlockPos laser = place(entry, LaserTower.LASER);
        List<BlockPos> consoles = List.of(place(entry, LaserTower.CONSOLE), place(entry, LaserTower.SIGN));
        this.chunks
                .place(world, plan, chunk -> {
                    ChunkPos here = new ChunkPos(chunk.getX(), chunk.getZ());
                    if (ChunkPos.of(chest).equals(here)) fillChest(chunk, chest);
                    if (ChunkPos.of(laser).equals(here)) this.lasers.install(block(chunk, laser));
                    consoles.stream()
                            .filter(console -> ChunkPos.of(console).equals(here))
                            .forEach(console -> this.lasers.installConsole(
                                    block(chunk, console),
                                    new LaserPos(world.getUID(), laser.x(), laser.y(), laser.z())));
                })
                .whenComplete((ignored, error) -> {
                    if (error != null) failed(world, error);
                    else this.scheduler.runGlobal(() -> finish(world, entry));
                });
    }

    /** On the global region. */
    private void finish(World world, Entry entry) {
        StationSite site = entry.site();
        if (site.atSpawn()) {
            BlockPos spawn = StationBlueprint.SPAWN;
            world.setSpawnLocation(site.x() + spawn.x(), entry.floor() + spawn.y(), site.z() + spawn.z());
        }
        this.marker.write(world, entry.finished());
        this.working.remove(world.getUID());
        this.logger.info("The moon station in world " + world.getName() + " is finished at " + coordinates(entry)
                + (site.atSpawn() ? "" : " (not at the spawn: players have built there)"));
        ready(world);
    }

    private void failed(World world, Throwable error) {
        this.working.remove(world.getUID());
        this.logger.log(
                Level.WARNING,
                "The moon station in world " + world.getName() + " could not be built, next try on the next start",
                error);
    }

    private static String coordinates(Entry entry) {
        return entry.site().x() + " " + (entry.floor() + 1) + " " + entry.site().z();
    }

    /** Where somebody stands who is at this place of a building. */
    static Location location(World world, Entry entry, BlockPos pos) {
        BlockPos place = place(entry, pos);
        return new Location(world, place.x() + 0.5, place.y(), place.z() + 0.5);
    }

    /** A place of the blueprint in the world. */
    private static BlockPos place(Entry entry, BlockPos pos) {
        return new BlockPos(
                entry.site().x() + pos.x(),
                entry.floor() + pos.y(),
                entry.site().z() + pos.z());
    }

    private static Block block(Chunk chunk, BlockPos pos) {
        return chunk.getBlock(pos.x() & 15, pos.y(), pos.z() & 15);
    }

    /** A modest start: there is no wood and no grass on the moon. */
    private static void fillChest(Chunk chunk, BlockPos pos) {
        if (!(block(chunk, pos).getState(false) instanceof Chest chest)) return;
        chest.getBlockInventory().clear();
        chest.getBlockInventory()
                .addItem(
                        ItemStack.of(Material.BREAD, 16),
                        ItemStack.of(Material.IRON_PICKAXE),
                        ItemStack.of(Material.TORCH, 32),
                        ItemStack.of(Material.OAK_LOG, 16),
                        ItemStack.of(Material.OAK_SAPLING, 8),
                        ItemStack.of(Material.DIRT, 16),
                        ItemStack.of(Material.WHEAT_SEEDS, 16),
                        ItemStack.of(Material.WHEAT, 8),
                        ItemStack.of(Material.BUCKET));
    }
    // endregion
}
