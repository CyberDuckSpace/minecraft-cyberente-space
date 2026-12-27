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
package de.datenente.cyberente.space.vehicles;

import de.datenente.cyberente.configuration.WorldsConfig;
import de.datenente.cyberente.space.mars.MarsGenerator;
import de.datenente.cyberente.space.moon.terrain.MoonGenerator;
import java.util.function.Predicate;
import org.bukkit.World;

/** The worlds where some models are faster: those of worlds.json, and moon and Mars from the bukkit.yml. */
public final class SpaceWorlds implements Predicate<World> {

    private final WorldsConfig worldsConfig;

    public SpaceWorlds(WorldsConfig worldsConfig) {
        this.worldsConfig = worldsConfig;
    }

    @Override
    public boolean test(World world) {
        return world.getGenerator() instanceof MoonGenerator
                || world.getGenerator() instanceof MarsGenerator
                || this.worldsConfig.isSpaceWorld(world.getName());
    }
}
