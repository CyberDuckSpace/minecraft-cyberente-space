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

import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.mars.MarsGenerator;
import de.datenente.cyberente.space.mars.MarsGround;
import de.datenente.cyberente.space.moon.terrain.MoonGenerator;
import de.datenente.cyberente.space.moon.terrain.MoonGround;
import java.util.Arrays;
import java.util.Optional;
import java.util.function.Predicate;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;

/** Where missions take place. */
public enum Planet {
    MOON(
            "mission.planet.moon",
            Feature.MOON,
            world -> world.getGenerator() instanceof MoonGenerator,
            MoonGround::isNatural,
            MoonGround::isSurface),
    MARS(
            "mission.planet.mars",
            Feature.MARS,
            world -> world.getGenerator() instanceof MarsGenerator,
            MarsGround::isNatural,
            MarsGround::isSurface);

    private static final int CHUNK = 16;

    /** More built columns than the sites of missions themselves have. */
    private static final int MAX_BUILT = 32;

    private final String nameKey;
    private final Feature feature;
    private final Predicate<World> worlds;
    private final Predicate<Material> natural;
    private final Predicate<Material> surface;

    Planet(
            String nameKey,
            Feature feature,
            Predicate<World> worlds,
            Predicate<Material> natural,
            Predicate<Material> surface) {
        this.nameKey = nameKey;
        this.feature = feature;
        this.worlds = worlds;
        this.natural = natural;
        this.surface = surface;
    }

    public static Optional<Planet> of(World world) {
        return Arrays.stream(values())
                .filter(planet -> planet.worlds.test(world))
                .findFirst();
    }

    /** The planet with this switch. */
    public static Optional<Planet> of(Feature feature) {
        return Arrays.stream(values())
                .filter(planet -> planet.feature == feature)
                .findFirst();
    }

    /** Its name after "auf dem". */
    public String nameKey() {
        return this.nameKey;
    }

    /** Its switch. */
    public Feature feature() {
        return this.feature;
    }

    /** Whether the planet itself consists of it; everything else was built. */
    public boolean isNatural(Material type) {
        return this.natural.test(type);
    }

    /** Whether the ground of this chunk is as it was made: nobody has built there. On its region. */
    public boolean isUntouched(Chunk chunk) {
        int built = 0;
        for (int column = 0; column < CHUNK * CHUNK; column++) {
            int x = (chunk.getX() << 4) + column % CHUNK;
            int z = (chunk.getZ() << 4) + column / CHUNK;
            if (!isNatural(chunk.getWorld().getHighestBlockAt(x, z).getType())) built++;
        }
        return built <= MAX_BUILT;
    }

    /**
     * Where somebody can stand on natural ground, never on roofs or floors of buildings. Empty as well if the chunk is
     * not loaded or belongs to another region. On the region of the place.
     */
    public Optional<Location> ground(World world, int x, int z) {
        if (!world.isChunkLoaded(x >> 4, z >> 4) || !Bukkit.isOwnedByCurrentRegion(world, x >> 4, z >> 4)) {
            return Optional.empty();
        }
        Block ground = world.getHighestBlockAt(x, z);
        return this.surface.test(ground.getType())
                ? Optional.of(ground.getLocation().add(0.5, 1, 0.5))
                : Optional.empty();
    }
}
