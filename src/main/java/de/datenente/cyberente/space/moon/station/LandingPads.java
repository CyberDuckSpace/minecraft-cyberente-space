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
import de.datenente.cyberente.space.mars.MarsGenerator;
import de.datenente.cyberente.space.moon.station.StationMarker.Entry;
import de.datenente.cyberente.space.moon.station.StationMarker.Version;
import de.datenente.cyberente.space.moon.station.StationSite.ChunkPos;
import java.util.ArrayList;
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
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.data.BlockData;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.WorldLoadEvent;

/**
 * Builds the landing pads of the UFOs once per world, with the same care as the {@link MoonStation}: only where players
 * have built nothing, and never again once they are finished. The moon gets a pad beside its station, also beside
 * stations that were there before; Mars gets a small station with a pad.
 */
public final class LandingPads implements Listener {

    private static final long START_DELAY_TICKS = 100L;

    private static final int PAD_TRANSITION = 6;

    /** Pad and dome of the small station on Mars lie within this distance from its middle. */
    public static final int MARS_STATION_RADIUS = PadBlueprint.STATION_RADIUS;

    static final Terrain MOON_TERRAIN = Terrain.moon(PadBlueprint.PAD_RADIUS, PAD_TRANSITION);
    static final Terrain MARS_TERRAIN = Terrain.mars(PadBlueprint.STATION_RADIUS, 2 * PAD_TRANSITION);

    /** Distances of the pad from the hub of the moon station: next to its flattened ground, then further away. */
    private static final int[] MOON_DISTANCES = {
        MoonStation.TERRAIN.reach() + PadBlueprint.PAD_RADIUS, 120,
    };

    /** East, west, north, south: the garage opens to the south. */
    private static final int[][] DIRECTIONS = {{1, 0}, {-1, 0}, {0, -1}, {0, 1}};

    /** A large station has wings in the west and north. */
    private static final int[][] FREE_DIRECTIONS = {{1, 0}, {0, 1}};

    private final Logger logger;
    private final TaskScheduler scheduler;
    private final StationChunks chunks;
    private final StationMarker marker = new StationMarker("landing_pad");
    private final MoonStation moonStation;
    private final StationFittings fittings;
    private final BooleanSupplier onMoon;
    private final BooleanSupplier onMars;

    /** Worlds whose pad is being planned or built. */
    private final Set<UUID> working = ConcurrentHashMap.newKeySet();

    private final List<Consumer<World>> readyListeners = new CopyOnWriteArrayList<>();

    /**
     * @param onMoon whether moon worlds get new pads at the moment
     * @param onMars the same for Mars worlds
     */
    public LandingPads(
            Logger logger,
            TaskScheduler scheduler,
            MoonStation moonStation,
            StationFittings fittings,
            BooleanSupplier onMoon,
            BooleanSupplier onMars) {
        this.logger = logger;
        this.scheduler = scheduler;
        this.chunks = new StationChunks(scheduler);
        this.moonStation = moonStation;
        this.fittings = fittings;
        this.onMoon = onMoon;
        this.onMars = onMars;
        moonStation.onReady(this::startOnMoon);
    }

    /** The pad of the moon, which looks the same beside all stations. */
    private static final StationLayout MOON_PAD =
            new StationLayout(PadBlueprint.pad().blocks(), MOON_TERRAIN, pos -> false, Map.of(), List.of());

    /** What is built in a world. */
    private static StationLayout layout(World world, Version version) {
        return isMars(world) ? StationLayout.mars(version) : MOON_PAD;
    }

    public static boolean isMars(World world) {
        return world.getGenerator() instanceof MarsGenerator;
    }

    // region Where to land
    /** The places for UFOs on the finished pad of a world, the best first. On the global region. */
    public List<Location> landing(World world) {
        return this.marker.read(world).filter(Entry::done).stream()
                .flatMap(entry -> PadBlueprint.landing(isMars(world)).stream()
                        .map(place -> new Location(
                                world,
                                entry.site().x() + place.x() + 0.5,
                                entry.floor() + place.y(),
                                entry.site().z() + place.z() + 0.5)))
                .toList();
    }

    /**
     * Where players arrive without a UFO: beside the target of the finished pad on the moon, on Mars in the dome of the
     * station. On the global region.
     */
    public Optional<Location> arrival(World world) {
        return this.marker.read(world).filter(Entry::done).map(entry -> {
            if (isMars(world)) return MoonStation.location(world, entry, PadBlueprint.STATION_SPAWN);
            Location place = MoonStation.location(world, entry, PadBlueprint.PAD_ARRIVAL);
            place.setYaw(PadBlueprint.PAD_ARRIVAL_YAW);
            return place;
        });
    }
    // endregion

    // region Mission leader
    /** Where the mission leader stands in the small station; empty until it is finished. On the global region. */
    public Optional<Location> leaderPlace(World world) {
        return personPlace(world, PadBlueprint.STATION_LEADER, PadBlueprint.STATION_LEADER_YAW);
    }

    /** Where the shopkeeper of the small station stands; empty until it is finished. On the global region. */
    public Optional<Location> shopPlace(World world) {
        return personPlace(world, PadBlueprint.STATION_SHOP, PadBlueprint.STATION_SHOP_YAW);
    }

    /** Where the one who buys from players stands there; empty until it is finished. On the global region. */
    public Optional<Location> buyerPlace(World world) {
        return personPlace(world, PadBlueprint.STATION_BUYER, PadBlueprint.STATION_BUYER_YAW);
    }

    private Optional<Location> personPlace(World world, BlockPos feet, float yaw) {
        if (!isMars(world)) return Optional.empty();
        return this.marker.read(world).filter(Entry::done).map(entry -> {
            Location place = MoonStation.location(world, entry, feet);
            place.setYaw(yaw);
            return place;
        });
    }

    /** The middle of the finished small station of a Mars world. On the global region. */
    public Optional<Location> center(World world) {
        if (!isMars(world)) return Optional.empty();
        return this.marker
                .read(world)
                .filter(Entry::done)
                .map(entry -> MoonStation.location(world, entry, new BlockPos(0, 1, 0)));
    }

    /** Runs {@code listener} on the global region for each world whose pad is finished, also after a restart. */
    public void onReady(Consumer<World> listener) {
        this.readyListeners.add(listener);
    }

    private void ready(World world) {
        this.readyListeners.forEach(listener -> listener.accept(world));
    }
    // endregion

    // region Start
    @EventHandler
    public void onWorldLoad(WorldLoadEvent event) {
        World world = event.getWorld();
        if (isMars(world)) this.scheduler.runGlobalLater(() -> startOnMars(world), START_DELAY_TICKS);
    }

    /** Mars was switched on: worlds that are already loaded get their station. On the global region. */
    public void buildMissingOnMars() {
        Bukkit.getWorlds().stream().filter(LandingPads::isMars).forEach(this::startOnMars);
    }

    private void startOnMars(World world) {
        // Unloaded or deleted in the meantime
        if (!this.onMars.getAsBoolean() || Bukkit.getWorld(world.getUID()) == null) return;
        Location spawn = world.getSpawnLocation();
        start(world, StationSite.candidates(spawn.getBlockX(), spawn.getBlockZ()));
    }

    /** The station of a moon world is finished, maybe since long ago. On the global region. */
    private void startOnMoon(World world) {
        if (!this.onMoon.getAsBoolean()) return;
        this.moonStation.entry(world).ifPresent(station -> start(world, besides(station.site(), station.isLarge())));
    }

    static List<StationSite> besides(StationSite station, boolean isLarge) {
        List<StationSite> sites = new ArrayList<>();
        for (int distance : MOON_DISTANCES) {
            for (int[] direction : isLarge ? FREE_DIRECTIONS : DIRECTIONS) {
                sites.add(new StationSite(
                        station.x() + direction[0] * distance, station.z() + direction[1] * distance, false));
            }
        }
        return sites;
    }

    private void start(World world, List<StationSite> sites) {
        Entry entry = this.marker.read(world).orElse(null);
        if (entry != null && entry.done()) {
            ready(world);
            return;
        }
        if (!this.working.add(world.getUID())) return;
        StationLayout plan = layout(world, entry == null ? Version.NEWEST : entry.version());
        Map<BlockPos, BlockData> blocks;
        try {
            blocks = MoonStation.parse(plan.blocks());
        } catch (IllegalArgumentException ex) {
            this.working.remove(world.getUID());
            this.logger.log(Level.SEVERE, "The landing pad has an invalid block, nothing was built", ex);
            return;
        }
        if (entry == null) search(world, plan, blocks, sites, 0);
        // After a restart; the blocks there are the unfinished pad, so they are not checked
        else survey(world, plan, entry.site(), survey -> build(world, plan, blocks, survey, entry));
    }
    // endregion

    // region Building
    /** The small station on Mars; the pad on the moon has no rooms. */
    public void addRooms(StationRooms rooms) {
        rooms.add(world -> !isMars(world)
                ? Optional.empty()
                : this.marker
                        .read(world)
                        .filter(Entry::done)
                        .map(entry -> new StationRooms.Rooms(
                                entry.site(),
                                entry.floor(),
                                StationLayout.mars(entry).rooms())));
    }

    /** Players must not take finished pads and the small station apart. */
    public void protect(StationZone zone) {
        zone.add(world -> this.marker.read(world).filter(Entry::done).stream()
                .map(entry -> StationZone.Building.of(entry, layout(world, entry.version()))));
    }

    /** On the global region. */
    Optional<Entry> entry(World world) {
        return this.marker.read(world);
    }

    /** The middle of the pad itself: on Mars the building is larger. */
    static BlockPos padMiddle(World world, Entry entry) {
        int north = isMars(world) ? PadBlueprint.STATION_PAD_Z : 0;
        return new BlockPos(entry.site().x(), 0, entry.site().z() + north);
    }

    /** Takes the first site without player blocks. */
    private void search(
            World world, StationLayout plan, Map<BlockPos, BlockData> blocks, List<StationSite> sites, int index) {
        if (index >= sites.size()) {
            this.working.remove(world.getUID());
            this.logger.warning("No free place for the landing pad in world " + world.getName()
                    + ": there are player-built blocks at all sites, UFOs land beside them");
            return;
        }
        StationSite site = sites.get(index);
        survey(world, plan, site, survey -> {
            OptionalInt floor = survey.freeFloor();
            if (floor.isEmpty()) search(world, plan, blocks, sites, index + 1);
            else build(world, plan, blocks, survey, new Entry(site, floor.getAsInt(), false));
        });
    }

    /** Hands the surveyed site to {@code next} on an async thread. */
    private void survey(World world, StationLayout plan, StationSite site, Consumer<StationSurvey> next) {
        int minHeight = world.getMinHeight();
        int maxHeight = world.getMaxHeight();
        this.chunks.snapshots(world, site.chunks(plan.terrain())).whenComplete((snapshots, error) -> {
            if (error != null) {
                failed(world, error);
                return;
            }
            this.scheduler.runAsync(() -> {
                try {
                    next.accept(new StationSurvey(site, plan.terrain(), snapshots, minHeight, maxHeight));
                } catch (RuntimeException ex) {
                    failed(world, ex);
                }
            });
        });
    }

    private void build(
            World world, StationLayout plan, Map<BlockPos, BlockData> blocks, StationSurvey survey, Entry entry) {
        Map<ChunkPos, List<StationChunks.Placement>> placements = survey.placements(entry.floor(), blocks);
        this.scheduler.runGlobal(() -> {
            this.marker.write(world, entry);
            this.chunks
                    .place(
                            world,
                            placements,
                            chunk -> this.fittings.fit(
                                    chunk, entry, plan, placements.get(new ChunkPos(chunk.getX(), chunk.getZ()))))
                    .whenComplete((ignored, error) -> {
                        if (error != null) failed(world, error);
                        else this.scheduler.runGlobal(() -> finish(world, entry));
                    });
        });
    }

    /** On the global region. */
    private void finish(World world, Entry entry) {
        StationSite site = entry.site();
        if (site.atSpawn()) {
            BlockPos spawn = PadBlueprint.STATION_SPAWN;
            world.setSpawnLocation(site.x() + spawn.x(), entry.floor() + spawn.y(), site.z() + spawn.z());
        }
        this.marker.write(world, entry.finished());
        this.working.remove(world.getUID());
        this.logger.info("The landing pad in world " + world.getName() + " is finished at " + site.x() + " "
                + (entry.floor() + 1) + " " + site.z());
        ready(world);
    }

    private void failed(World world, Throwable error) {
        this.working.remove(world.getUID());
        this.logger.log(
                Level.WARNING,
                "The landing pad in world " + world.getName() + " could not be built, next try on the next start",
                error);
    }
    // endregion
}
