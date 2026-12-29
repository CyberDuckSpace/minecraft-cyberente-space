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

import java.util.Locale;
import java.util.Random;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.generator.WorldInfo;
import org.jetbrains.annotations.NotNull;

/**
 * The landscape of the game, for a planet that needs none of its own. The generator is also how such a world is told from
 * the old ones: those have none. A planet with a landscape of its own overrides the steps.
 */
public class PlanetGenerator extends ChunkGenerator {

    /** The ground is not known before there are chunks; the station moves the spawn into its middle. */
    private static final int SPAWN_HEIGHT = 80;

    private final String planet;

    /** @param planet the id of its world type, saved in {@code worlds.json} */
    public PlanetGenerator(String planet) {
        this.planet = planet.toUpperCase(Locale.ROOT);
    }

    public String planet() {
        return this.planet;
    }

    /** Whether nobody builds anywhere in the world; otherwise only the station is protected. */
    public boolean isProtected() {
        return true;
    }

    /** Whether the whole world is protected. */
    static boolean protects(World world) {
        return world.getGenerator() instanceof PlanetGenerator generator && generator.isProtected();
    }

    public static boolean isOf(World world, String planet) {
        return world.getGenerator() instanceof PlanetGenerator generator && generator.planet.equals(planet);
    }

    /** Fixed, so nobody has to wait while the game looks for a nice place and makes chunks for that. */
    @Override
    public @NotNull Location getFixedSpawnLocation(@NotNull World world, @NotNull Random random) {
        return new Location(world, 0.5, SPAWN_HEIGHT, 0.5);
    }

    // region Everything as in the game
    @Override
    public boolean shouldGenerateNoise(@NotNull WorldInfo world, @NotNull Random random, int chunkX, int chunkZ) {
        return true;
    }

    @Override
    public boolean shouldGenerateSurface(@NotNull WorldInfo world, @NotNull Random random, int chunkX, int chunkZ) {
        return true;
    }

    @Override
    public boolean shouldGenerateCaves(@NotNull WorldInfo world, @NotNull Random random, int chunkX, int chunkZ) {
        return true;
    }

    @Override
    public boolean shouldGenerateDecorations(@NotNull WorldInfo world, @NotNull Random random, int chunkX, int chunkZ) {
        return true;
    }

    @Override
    public boolean shouldGenerateMobs(@NotNull WorldInfo world, @NotNull Random random, int chunkX, int chunkZ) {
        return true;
    }

    @Override
    public boolean shouldGenerateStructures(@NotNull WorldInfo world, @NotNull Random random, int chunkX, int chunkZ) {
        return true;
    }
    // endregion
}
