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

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.build.SignText;
import de.datenente.cyberente.space.moon.air.AirBlock;
import de.datenente.cyberente.space.moon.laser.LaserPos;
import de.datenente.cyberente.space.moon.laser.MoonLasers;
import de.datenente.cyberente.space.moon.station.StationChunks.Placement;
import de.datenente.cyberente.space.moon.station.StationMarker.Entry;
import de.datenente.cyberente.space.moon.station.StationSite.ChunkPos;
import java.util.List;
import org.bukkit.Chunk;
import org.bukkit.block.Block;
import org.bukkit.block.Sign;

/** Makes what was just built in a chunk of a main station work: lasers with their consoles, signs and air ducts. */
public final class StationFittings {

    private final MoonLasers lasers;
    private final Messages messages;

    public StationFittings(MoonLasers lasers, Messages messages) {
        this.lasers = lasers;
        this.messages = messages;
    }

    /** On the thread of the region. */
    void fit(Chunk chunk, Entry station, StationLayout layout, List<Placement> placements) {
        for (LaserTower.Place place : layout.lasers()) laser(chunk, station, place);
        layout.signs().forEach((relative, text) -> {
            BlockPos pos = inWorld(station, relative);
            if (isIn(chunk, pos) && block(chunk, pos).getState() instanceof Sign sign) {
                SignText.write(sign, this.messages.lines(text));
            }
        });
        AirBlock.markBuilt(chunk, placements);
    }

    private void laser(Chunk chunk, Entry station, LaserTower.Place place) {
        BlockPos laser = inWorld(station, place.laser());
        if (isIn(chunk, laser)) this.lasers.install(block(chunk, laser));
        LaserPos target = new LaserPos(chunk.getWorld().getUID(), laser.x(), laser.y(), laser.z());
        for (BlockPos relative : List.of(place.console(), place.sign())) {
            BlockPos console = inWorld(station, relative);
            if (isIn(chunk, console)) this.lasers.installConsole(block(chunk, console), target);
        }
    }

    private static boolean isIn(Chunk chunk, BlockPos pos) {
        return ChunkPos.of(pos).equals(new ChunkPos(chunk.getX(), chunk.getZ()));
    }

    private static BlockPos inWorld(Entry station, BlockPos pos) {
        StationSite site = station.site();
        return new BlockPos(site.x() + pos.x(), station.floor() + pos.y(), site.z() + pos.z());
    }

    private static Block block(Chunk chunk, BlockPos pos) {
        return chunk.getBlock(pos.x() & 15, pos.y(), pos.z() & 15);
    }
}
