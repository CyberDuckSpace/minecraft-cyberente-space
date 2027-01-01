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

import de.datenente.cyberente.scheduler.PaperFoliaTaskScheduler;
import de.datenente.cyberente.space.CyberEnteSpace;
import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.race.RaceModule;
import de.datenente.cyberente.space.race.times.RaceTimes;
import de.datenente.cyberente.space.town.TownFixtures;
import de.datenente.cyberente.space.town.times.PondBoard;
import de.datenente.cyberente.space.town.times.PondTimes;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.TextDisplay;
import org.bukkit.plugin.java.JavaPlugin;

/** The board with the best times at the pond of {@link TownCableChecks}. */
final class TownBoardChecks {

    /** Around the middle of the pond. */
    private static final int RADIUS = 40;

    private final SpaceServerTest server;
    private final TownCableChecks pond;

    TownBoardChecks(SpaceServerTest server, TownCableChecks pond) {
        this.server = server;
        this.pond = pond;
    }

    /** Also while its chunk is at the edge of the loaded ones, where a new entity is not valid. */
    void run(PaperFoliaTaskScheduler scheduler) throws Exception {
        var races = CyberEnteSpace.class.getDeclaredField("races");
        races.setAccessible(true);
        RaceTimes times = ((RaceModule) races.get(JavaPlugin.getPlugin(CyberEnteSpace.class))).times();
        PondBoard board = new PondBoard(
                scheduler,
                new TownFixtures(scheduler),
                new PondTimes(scheduler, this.server.texts(), times),
                this.pond::isEnabled);
        this.pond.load(false);
        Location place = this.pond.place(new BlockPos(-5, 2, 10));
        World world = place.getWorld();
        int x = place.getBlockX() >> 4;
        int z = place.getBlockZ() >> 4;
        Location near = place.clone().add(0, 0, 2 * 16);
        this.server.onServer(() -> {
            world.setChunkForceLoaded(x, z + 2, true);
            board.start();
            board.putInto(this.pond.town());
            return null;
        });
        BaseChecks.patiently(() -> this.server.at(near, near::isChunkLoaded), "not loaded");
        Thread.sleep(12_000);
        this.server.at(near, () -> {
            isTrue(world.isChunkLoaded(x, z), "the chunk of the board is not loaded");
            Chunk.LoadLevel level = world.getChunkAt(x, z).getLoadLevel();
            isTrue(level != Chunk.LoadLevel.ENTITY_TICKING, "it is not at the edge");
            return null;
        });
        this.pond.load(true);
        BaseChecks.patiently(() -> boards() > 0, "no board");
        Thread.sleep(6000);
        isTrue(boards() == 1, boards() + " boards");
        this.server.onServer(() -> {
            world.setChunkForceLoaded(x, z + 2, false);
            return null;
        });
        this.pond.enable(false);
        BaseChecks.patiently(() -> boards() == 0, "the board stays");
        this.pond.enable(true);
        BaseChecks.patiently(this.pond::isThere, "no gondola");
    }

    private int boards() throws Exception {
        Location middle = this.pond.place(new BlockPos(0, 0, 0));
        return this.server.at(
                middle,
                () -> middle.getWorld()
                        .getNearbyEntitiesByType(TextDisplay.class, middle, RADIUS)
                        .size());
    }
}
