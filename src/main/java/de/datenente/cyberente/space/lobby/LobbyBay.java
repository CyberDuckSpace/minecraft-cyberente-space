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

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.places.SafePlace;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.build.SignText;
import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.moon.station.StationSite.ChunkPos;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;
import java.util.logging.Logger;
import java.util.stream.IntStream;
import net.kyori.adventure.text.Component;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Sign;
import org.bukkit.event.Listener;

/** The {@link BayBlueprint} in the lobby worlds: players who died arrive there. */
public final class LobbyBay {

    private static final int CHUNK_MASK = 15;

    private final Messages messages;
    private final LobbyExtension room;

    /** Players who die together arrive in front of different capsules. */
    private final AtomicInteger next = new AtomicInteger();

    public LobbyBay(Logger logger, TaskScheduler scheduler, Messages messages, BooleanSupplier enabled) {
        this.messages = messages;
        this.room = new LobbyExtension(
                logger,
                scheduler,
                enabled,
                new LobbyExtension.Plan("medical bay", SpaceKeys.of("lobby_bay"), BayBlueprint.create()),
                this::label);
    }

    Listener listener() {
        return this.room;
    }

    /** For lobbies that are loaded already. */
    public void buildMissing() {
        this.room.buildMissing();
    }

    /** One of the places, free or not: to get to the region of the bay. */
    static Location entrance(World lobby) {
        return LobbyGenerator.standing(lobby, BayBlueprint.ARRIVALS.getFirst());
    }

    /** A free place in front of a capsule, empty without a finished room. On the thread of the region. */
    public Optional<Location> arrival(World lobby) {
        if (!this.room.isFinished(lobby)) return Optional.empty();
        List<BlockPos> places = BayBlueprint.ARRIVALS;
        // Usually nobody is in the lobby, and without its chunk no place would count as free; all are in the same one
        entrance(lobby).getChunk();
        int first = this.next.getAndIncrement();
        return IntStream.range(0, places.size())
                .mapToObj(index -> places.get(Math.floorMod(first + index, places.size())))
                .map(place -> LobbyGenerator.standing(lobby, place))
                .filter(SafePlace::isSafe)
                .findFirst();
    }

    // region Signs
    private void label(Chunk chunk) {
        write(chunk, BayBlueprint.NAME_SIGN, List.of(this.messages.text("space-station.bay.title")));
        write(
                chunk,
                BayBlueprint.EXIT_SIGN,
                List.of(
                        this.messages.text("space-station.bay.exit"),
                        this.messages.text("space-station.bay.exit-spawn")));
    }

    /** Below an empty line, if the sign is in this chunk. */
    private static void write(Chunk chunk, BlockPos relative, List<Component> lines) {
        BlockPos pos = LobbyExtension.inWorld(relative);
        if (!ChunkPos.of(pos).equals(new ChunkPos(chunk.getX(), chunk.getZ()))) return;
        if (!(chunk.getBlock(pos.x() & CHUNK_MASK, pos.y(), pos.z() & CHUNK_MASK)
                        .getState()
                instanceof Sign sign)) return;
        List<Component> text = new ArrayList<>(List.of(Component.empty()));
        text.addAll(lines);
        SignText.write(sign, text);
    }
    // endregion
}
