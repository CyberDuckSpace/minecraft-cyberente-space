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
package de.datenente.cyberente.space.missions;

import de.datenente.cyberente.space.moon.station.MoonStation;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.bukkit.Difficulty;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.WorldBorder;
import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.WorldUnloadEvent;
import org.jspecify.annotations.Nullable;

/**
 * Places for missions around the stations of moon and Mars: inside the world border, outside of the protected zones and not
 * where somebody has built. The same seed always gives the same place, as long as nothing comes in its way. No chunk is
 * loaded for that, so what players have built is only seen when somebody comes close, see {@link #mayUse}. From any thread.
 */
public final class MissionPlaces implements Listener {

    /** @param middle of the finished station */
    private record Station(Planet planet, Location middle) {}

    /** @param x of the chunk */
    private record Built(UUID world, int x, int z) {

        static Built at(Location place) {
            return new Built(place.getWorld().getUID(), place.getBlockX() >> 4, place.getBlockZ() >> 4);
        }
    }

    private static final int NEAR_SIDE_BASES = 3;

    /** So many other seeds are tried until a place is free. */
    private static final int ATTEMPTS = 24;

    /** The place itself, then those around it: whoever is on the way there does not have to go far. */
    private static final List<int[]> AROUND = around(48, 96);

    /** Room for a site and those who are there (blocks). */
    private static final int BORDER_MARGIN = 24;

    /** A place outside of the world border comes closer by this factor, but not closer than {@link #CLOSEST} blocks. */
    private static final double CLOSER = 0.75;

    private static final double CLOSEST = 100;

    private final Predicate<Planet> enabled;

    /** Where somebody arrives in the side bases of a world. */
    private final Function<World, List<Location>> sideBases;

    private final Predicate<Block> isProtected;

    /** Where players have built. After a restart it is found out again. */
    private final Set<Built> built = ConcurrentHashMap.newKeySet();

    /** By world, in the order they were found. */
    private final Map<UUID, Station> stations = Collections.synchronizedMap(new LinkedHashMap<>());

    /**
     * @param enabled whether a planet is switched on
     * @param sideBases asked from any thread, always in the same order
     * @param isProtected asked from any thread, also for chunks that are not loaded
     */
    public MissionPlaces(
            Predicate<Planet> enabled, Function<World, List<Location>> sideBases, Predicate<Block> isProtected) {
        this.enabled = enabled;
        this.sideBases = sideBases;
        this.isProtected = isProtected;
    }

    public void add(Planet planet, Location station) {
        this.stations.put(station.getWorld().getUID(), new Station(planet, station));
    }

    @EventHandler
    public void onWorldUnload(WorldUnloadEvent event) {
        UUID world = event.getWorld().getUID();
        this.stations.remove(world);
        this.built.removeIf(chunk -> chunk.world().equals(world));
    }

    /** Without a station there is nowhere to go. */
    public boolean areKnown(Planet planet) {
        return this.enabled.test(planet) && ofPlanet(planet).findFirst().isPresent();
    }

    /** Whether there can be enemies: a peaceful world has none. */
    public boolean areDangerous(Planet planet) {
        return this.enabled.test(planet)
                && ofPlanet(planet)
                        .findFirst()
                        .filter(world -> world.middle().getWorld().getDifficulty() != Difficulty.PEACEFUL)
                        .isPresent();
    }

    /** Nearby, see {@link #find(Planet, World, MissionArea, Distance, String)}. */
    public Optional<Location> find(Planet planet, World here, MissionArea area, String seed) {
        return find(planet, here, area, null, seed);
    }

    /**
     * In {@code here} if it has a station on this planet, otherwise in the first world with one. Without a height.
     *
     * @param far see {@link Assignment#distance}
     */
    public Optional<Location> find(Planet planet, World here, MissionArea area, @Nullable Distance far, String seed) {
        return station(planet, here).map(station -> choose(station, area, far, seed));
    }

    // region Free places
    private Location choose(Location station, MissionArea area, @Nullable Distance far, String seed) {
        for (int attempt = 0; attempt < ATTEMPTS; attempt++) {
            MissionArea.Offset offset = insideBorder(station, area.offset(seed(seed, attempt), far));
            for (int[] step : AROUND) {
                Location place = place(station, offset.plus(step[0], step[1]));
                if (isFree(place, station)) return place;
            }
        }
        return place(station, insideBorder(station, area.offset(seed, far)));
    }

    private static String seed(String seed, int attempt) {
        return attempt == 0 ? seed : seed + "#" + attempt;
    }

    private static List<int[]> around(int... distances) {
        List<int[]> steps = new ArrayList<>();
        steps.add(new int[] {0, 0});
        for (int distance : distances) {
            for (int x = -1; x <= 1; x++) {
                for (int z = -1; z <= 1; z++) {
                    if (x != 0 || z != 0) steps.add(new int[] {x * distance, z * distance});
                }
            }
        }
        return List.copyOf(steps);
    }

    private static Location place(Location middle, MissionArea.Offset offset) {
        return new Location(
                middle.getWorld(), middle.getBlockX() + offset.x() + 0.5, 0, middle.getBlockZ() + offset.z() + 0.5);
    }

    private boolean isFree(Location place, Location station) {
        // The zones reach far above and below what they protect
        Block block = place.getWorld().getBlockAt(place.getBlockX(), station.getBlockY(), place.getBlockZ());
        return isInsideBorder(place) && !this.isProtected.test(block) && !this.built.contains(Built.at(place));
    }

    private static MissionArea.Offset insideBorder(Location station, MissionArea.Offset offset) {
        MissionArea.Offset closer = offset;
        while (!isInsideBorder(place(station, closer)) && closer.distance() > CLOSEST) closer = closer.times(CLOSER);
        return closer;
    }

    private static boolean isInsideBorder(Location place) {
        WorldBorder border = place.getWorld().getWorldBorder();
        Location middle = border.getCenter();
        double reach = border.getSize() / 2 - BORDER_MARGIN;
        return Math.abs(place.getX() - middle.getX()) <= reach && Math.abs(place.getZ() - middle.getZ()) <= reach;
    }

    /**
     * Whether something of a mission may appear at this place. If somebody has built there, the mission leads to another place
     * from now on. In a loaded chunk, on its region.
     *
     * @param now looks for the place again
     * @return true as well if there is no better place
     */
    public boolean mayUse(Location place, Supplier<Optional<Location>> now) {
        boolean isUntouched = Planet.of(place.getWorld())
                .filter(planet -> planet.isUntouched(place.getChunk()))
                .isPresent();
        if (isUntouched) return true;
        this.built.add(Built.at(place));
        return now.get().filter(place::equals).isPresent();
    }
    // endregion

    /**
     * Outside of a side base, in the same world as {@link #find}. Only the first ones count: later ones can be very far away,
     * and the target should not move when somebody discovers new land. Without a height.
     */
    public Optional<Location> besideSideBase(Planet planet, World here, String seed) {
        return station(planet, here).flatMap(station -> {
            List<Location> bases = this.sideBases.apply(station.getWorld());
            if (bases.isEmpty()) return Optional.empty();
            Location base = bases.get(Math.floorMod(seed.hashCode(), Math.min(bases.size(), NEAR_SIDE_BASES)));
            return IntStream.range(0, ATTEMPTS)
                    .mapToObj(attempt -> place(base, MissionArea.SIDE_BASE.offset(seed(seed, attempt))))
                    .filter(place -> !this.built.contains(Built.at(place)))
                    .findFirst()
                    .or(() -> Optional.of(place(base, MissionArea.SIDE_BASE.offset(seed))));
        });
    }

    /** On free ground around a base. Without a height. */
    public Location around(Location base, MissionArea area, String seed) {
        return choose(base, area, null, seed);
    }

    /** Whether a mission can lead to a side base. */
    public boolean areSideBasesKnown(Planet planet) {
        return this.enabled.test(planet)
                && ofPlanet(planet)
                        .findFirst()
                        .filter(station -> !this.sideBases
                                .apply(station.middle().getWorld())
                                .isEmpty())
                        .isPresent();
    }

    /** The garage of the moon station. Without a height. */
    public Optional<Location> garage(World here) {
        return station(Planet.MOON, here)
                .map(middle ->
                        new Location(middle.getWorld(), middle.getX(), 0, middle.getZ() + MoonStation.GARAGE_DISTANCE));
    }

    /** The middle of the station, in the same world as {@link #find}. */
    public Optional<Location> station(Planet planet, World here) {
        Station station = this.stations.get(here.getUID());
        if (station != null && station.planet() == planet) {
            return Optional.of(station.middle().clone());
        }
        return ofPlanet(planet).findFirst().map(found -> found.middle().clone());
    }

    private Stream<Station> ofPlanet(Planet planet) {
        synchronized (this.stations) {
            return List.copyOf(this.stations.values()).stream().filter(station -> station.planet() == planet);
        }
    }
}
