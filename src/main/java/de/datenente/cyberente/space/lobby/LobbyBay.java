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
import de.datenente.cyberente.space.moon.station.BlockPos;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;
import java.util.logging.Logger;
import java.util.stream.IntStream;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.event.Listener;

/** The {@link BayBlueprint} in the lobby worlds: players who died arrive there. */
public final class LobbyBay {

    private final Messages messages;
    private final LobbyExtension room;

    /** In the room, also in one from before. */
    private final LobbyExtension machines;

    /** Players who die together arrive in front of different capsules. */
    private final AtomicInteger next = new AtomicInteger();

    public LobbyBay(Logger logger, TaskScheduler scheduler, Messages messages, BooleanSupplier enabled) {
        this.messages = messages;
        this.machines = new LobbyExtension(
                logger,
                scheduler,
                enabled,
                new LobbyExtension.Plan(
                        "revival machines",
                        SpaceKeys.of("lobby_bay_machines"),
                        RevivalMachineBlueprint.create(),
                        RevivalMachineBlueprint.before()),
                chunk -> {});
        this.room = new LobbyExtension(
                logger,
                scheduler,
                enabled,
                new LobbyExtension.Plan("medical bay", SpaceKeys.of("lobby_bay"), BayBlueprint.create()),
                this::label,
                (lobby, isThere) -> {
                    if (isThere) scheduler.runGlobal(() -> this.machines.start(lobby));
                });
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

    /** Whether somebody here has just come back. */
    static boolean isArrival(Location place) {
        return isChamber(place) || isOneOf(BayBlueprint.ARRIVALS, place);
    }

    /** Whether somebody here is in a machine. */
    static boolean isChamber(Location place) {
        return isOneOf(RevivalMachineBlueprint.CHAMBERS, place);
    }

    private static boolean isOneOf(List<BlockPos> places, Location place) {
        if (!LobbyGenerator.isLobby(place.getWorld())) return false;
        return places.contains(
                new BlockPos(place.getBlockX(), place.getBlockY() - LobbyGenerator.FLOOR_Y, place.getBlockZ()));
    }

    /**
     * A free place in a machine, or in front of it if there is none. Empty without a finished room. On the thread of the
     * region.
     */
    public Optional<Location> arrival(World lobby) {
        if (!this.room.isFinished(lobby)) return Optional.empty();
        // Usually nobody is in the lobby, and without its chunk no place would count as free; all are in the same one
        entrance(lobby).getChunk();
        int first = this.next.getAndIncrement();
        Optional<Location> chamber = this.machines.isFinished(lobby)
                ? free(lobby, RevivalMachineBlueprint.CHAMBERS, first)
                : Optional.empty();
        return chamber.or(() -> free(lobby, BayBlueprint.ARRIVALS, first));
    }

    private static Optional<Location> free(World lobby, List<BlockPos> places, int first) {
        return IntStream.range(0, places.size())
                .mapToObj(index -> places.get(Math.floorMod(first + index, places.size())))
                .map(place -> LobbyGenerator.standing(lobby, place))
                .filter(SafePlace::isSafe)
                .findFirst();
    }

    // region Signs
    private void label(Chunk chunk) {
        LobbySigns.write(chunk, BayBlueprint.NAME_SIGN, List.of(this.messages.text("space-station.bay.title")));
        LobbySigns.write(
                chunk,
                BayBlueprint.EXIT_SIGN,
                List.of(
                        this.messages.text("space-station.bay.exit"),
                        this.messages.text("space-station.bay.exit-spawn")));
    }
    // endregion
}
