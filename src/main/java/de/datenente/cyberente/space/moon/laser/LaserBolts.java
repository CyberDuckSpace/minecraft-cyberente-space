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
package de.datenente.cyberente.space.moon.laser;

import de.datenente.cyberente.platform.BedrockPacks;
import de.datenente.cyberente.platform.BedrockPlayers;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.updater.Version;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Vector;

/**
 * Shots that fly, for everybody: {@link LaserBolt} on Java, {@link BedrockBolt} on Bedrock. Bedrock players whose resource pack does
 * not have it yet see a line of particles.
 */
public final class LaserBolts {

    /** The first resource pack with bolts for Bedrock; with an older one they would be invisible. */
    static final Version FIRST_PACK = Version.of(6, 5, 0);

    /** Without a length it has no direction. */
    private static final double SHORTEST = 0.01;

    private final Plugin plugin;
    private final TaskScheduler scheduler;
    private final Predicate<Player> hasModel;

    public LaserBolts(Plugin plugin, TaskScheduler scheduler, BedrockPacks packs) {
        this(
                plugin,
                scheduler,
                player -> packs.version(player.getUniqueId(), BedrockPacks.CYBERENTE)
                        .filter(LaserBolts::isIn)
                        .isPresent());
    }

    /** @param hasModel whether the game of a Bedrock player has the model */
    public LaserBolts(Plugin plugin, TaskScheduler scheduler, Predicate<Player> hasModel) {
        this.plugin = plugin;
        this.scheduler = scheduler;
        this.hasModel = hasModel;
    }

    static boolean isIn(Version pack) {
        return !FIRST_PACK.isNewerThan(pack);
    }

    /** On the region of {@code from}. */
    public void show(Location from, Location to, LaserBolt.Look look) {
        Vector way = to.toVector().subtract(from.toVector());
        if (way.length() < SHORTEST) return;
        LaserBolt.fly(from, way, look, this.scheduler);
        Map<Boolean, List<Player>> bedrock =
                from.getWorld().getPlayersSeeingChunk(from.getBlockX() >> 4, from.getBlockZ() >> 4).stream()
                        .filter(BedrockPlayers::hasBedrockClient)
                        .collect(Collectors.partitioningBy(this.hasModel));
        LaserBolt.trail(from, way, look, bedrock.get(false));
        List<Player> viewers = bedrock.get(true);
        if (viewers.isEmpty()) return;
        boolean flies = BedrockBolt.fly(from, way, look.bedrockModel(), viewers, this.plugin, this.scheduler);
        if (!flies) LaserBolt.trail(from, way, look, viewers);
    }
}
