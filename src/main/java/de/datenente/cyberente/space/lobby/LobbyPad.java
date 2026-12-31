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

import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.battery.charging.ChargingPad;
import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.moon.station.PadPlaces;
import de.datenente.cyberente.space.moon.station.StationCanvas;
import de.datenente.cyberente.space.moon.station.StationSite.ChunkPos;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.logging.Logger;
import org.bukkit.Chunk;
import org.bukkit.block.Block;
import org.bukkit.event.Listener;

/** The charging pad in the floor of the lobby worlds, near Nova. */
final class LobbyPad {

    private static final int CHUNK_MASK = 15;

    private final LobbyExtension pad;

    LobbyPad(Logger logger, TaskScheduler scheduler, BooleanSupplier enabled) {
        BlockPos floor = floor();
        Map<BlockPos, String> blocks = Map.of(
                floor,
                ChargingPad.MATERIAL.getKey().getKey(),
                floor.up(1),
                StationCanvas.AIR,
                floor.up(2),
                StationCanvas.AIR);
        this.pad = new LobbyExtension(
                logger,
                scheduler,
                enabled,
                new LobbyExtension.Plan("charging pad", SpaceKeys.of("lobby_charging_pad"), blocks),
                chunk -> mark(chunk, LobbyExtension.inWorld(floor)));
    }

    /** Where nobody stands or arrives, relative to the middle of the lobby. */
    static BlockPos floor() {
        List<BlockPos> taken = new ArrayList<>(LobbyBlueprint.FLAG_SHOP);
        taken.addAll(List.of(LobbyBlueprint.SPAWN, LobbyBlueprint.SHOP, LobbyBlueprint.BUYER, LobbyBlueprint.LEADER));
        return PadPlaces.near(LobbyBlueprint.create(), LobbyBlueprint.SHOP, taken)
                .getFirst();
    }

    Listener listener() {
        return this.pad;
    }

    /** For lobbies that are loaded already. */
    void buildMissing() {
        this.pad.buildMissing();
    }

    private static void mark(Chunk chunk, BlockPos pos) {
        if (!ChunkPos.of(pos).equals(new ChunkPos(chunk.getX(), chunk.getZ()))) return;
        Block block = chunk.getBlock(pos.x() & CHUNK_MASK, pos.y(), pos.z() & CHUNK_MASK);
        ChargingPad.place(block);
    }
}
