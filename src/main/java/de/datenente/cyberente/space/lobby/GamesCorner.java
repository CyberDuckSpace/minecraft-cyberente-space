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
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.moon.station.BlockPos;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.logging.Logger;
import java.util.stream.IntStream;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.event.Listener;

/**
 * The corner for the games in the lobby worlds: the {@link GamesCornerBlueprint} with those who lead to the games, and beside it
 * the {@link RaceCornerBlueprint} with the car and the best times of the races, which was there first.
 */
public final class GamesCorner {

    /** On the worlds that have it. The key of the races is from the time when there were only those. */
    static final NamespacedKey RACES = SpaceKeys.of("lobby_races");

    static final NamespacedKey TERRACE = SpaceKeys.of("lobby_games");

    /** Near the spawn, for lobbies where players have built in the corner; the last one has no other place. */
    private static final List<List<BlockPos>> OTHERWISE =
            List.of(List.of(new BlockPos(7, 1, -5)), List.of(new BlockPos(5, 1, -7)), List.of());

    /** The car looks at whoever comes from the ring. */
    private static final float CAR_YAW = 135f;

    /** Behind the car, from its left to its right (degrees from the way straight on). */
    private static final List<Integer> BOARD_ANGLES = List.of(-75, -25, 25, 75);

    private static final double BOARD_DISTANCE = 5;
    private static final double BOARD_HEIGHT = 2.2;

    /** Away from the center of the lobby. */
    private static final int OUTWARD = 45;

    private final Messages messages;
    private final LobbyExtension races;
    private final LobbyExtension terrace;

    /**
     * @param enabled whether there is any game
     * @param settled gets a lobby as soon as the hosts can move in, also one where there is no corner; again after each start
     */
    public GamesCorner(
            Logger logger,
            TaskScheduler scheduler,
            Messages messages,
            BooleanSupplier enabled,
            Consumer<World> settled) {
        this.messages = messages;
        this.terrace = new LobbyExtension(
                logger,
                scheduler,
                enabled,
                new LobbyExtension.Plan(
                        "games corner", TERRACE, GamesCornerBlueprint.create(), GamesCornerBlueprint.before()),
                chunk -> LobbySigns.write(
                        chunk, GamesCornerBlueprint.SIGN, List.of(this.messages.text("space-station.games.title"))),
                (lobby, isThere) -> settled.accept(lobby));
        this.races = new LobbyExtension(
                logger,
                scheduler,
                enabled,
                new LobbyExtension.Plan("race corner", RACES, RaceCornerBlueprint.create()),
                chunk -> {},
                (lobby, isThere) -> {
                    if (isThere) scheduler.runGlobal(() -> this.terrace.start(lobby));
                    else settled.accept(lobby);
                });
    }

    public Listener listener() {
        return this.races;
    }

    /** For lobbies that are loaded already, and after something was switched on. */
    public void buildMissing() {
        this.races.buildMissing();
    }

    /** Whether the corner of the races is there. From any thread. */
    public boolean hasRaces(World world) {
        return this.races.isFinished(world);
    }

    /**
     * Where somebody who leads to a game can stand, the best place first.
     *
     * @param host from the west to the east
     */
    public static List<Location> places(World lobby, int host) {
        Location place = LobbyGenerator.standing(lobby, GamesCornerBlueprint.HOSTS.get(host));
        // At the ring, where people come from
        place.setYaw(180f);
        List<Location> places = new ArrayList<>(List.of(place));
        places.addAll(LobbyGenerator.facingSpawn(lobby, OTHERWISE.get(host)));
        return places;
    }

    public static Location car(World lobby) {
        return new Location(
                lobby,
                RaceCornerBlueprint.CENTER + 0.5,
                LobbyGenerator.FLOOR_Y + 1.0,
                RaceCornerBlueprint.CENTER + 0.5,
                CAR_YAW,
                0f);
    }

    /** Four, all in the same region as the car. */
    public static List<Location> boards(World lobby) {
        return IntStream.range(0, BOARD_ANGLES.size())
                .mapToObj(index -> {
                    double angle = Math.toRadians(OUTWARD + BOARD_ANGLES.get(index));
                    return car(lobby)
                            .add(Math.cos(angle) * BOARD_DISTANCE, BOARD_HEIGHT, Math.sin(angle) * BOARD_DISTANCE);
                })
                .toList();
    }
}
