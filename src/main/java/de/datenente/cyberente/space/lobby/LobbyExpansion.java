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
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.logging.Logger;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.event.Listener;

/**
 * Makes the lobbies larger: halls for trade, bases and training, the outer ring with four more docks, and beside the games the
 * terrace for rounds with its way to that ring. One after the other, as each of them opens the rails of those that are there; where
 * players have built, only that part is missing.
 */
public final class LobbyExpansion {

    /** In the order in which they are built. Never change a key: the part would be built again. */
    enum Part {
        TRADE("trade hall", "lobby_trade_hall", TradeHallBlueprint::create),
        BASES("hall of the bases", "lobby_bases_hall", BasesHallBlueprint::create),
        TRAINING("training hall", "lobby_training_hall", TrainingHallBlueprint::create),
        OUTER_RING("outer ring", "lobby_outer_ring", OuterRingBlueprint::create),
        ROUNDS("terrace for rounds", "lobby_rounds", RoundsBlueprint::create),
        RACE_WAY("way from the races to the outer ring", "lobby_race_way", RoundsBlueprint::way);

        private final String title;
        private final NamespacedKey key;
        private final Supplier<LobbyPart> blueprint;

        Part(String title, String key, Supplier<LobbyPart> blueprint) {
            this.title = title;
            this.key = SpaceKeys.of(key);
            this.blueprint = blueprint;
        }

        NamespacedKey key() {
            return this.key;
        }

        LobbyPart blueprint() {
            return this.blueprint.get();
        }
    }

    private final Logger logger;
    private final TaskScheduler scheduler;
    private final Messages messages;
    private final BooleanSupplier enabled;
    private final BooleanSupplier hasRounds;

    private final LobbyExtension tradeHall;
    private final LobbyExtension basesHall;
    private final LobbyExtension trainingHall;
    private final LobbyExtension outerRing;
    private final LobbyExtension rounds;
    private final LobbyExtension raceWay;

    /**
     * @param hasRounds whether rounds can be played at the moment
     * @param furnished gets a lobby on the global region once it has all halls it can have, again after each start
     */
    LobbyExpansion(
            Logger logger,
            TaskScheduler scheduler,
            Messages messages,
            BooleanSupplier enabled,
            BooleanSupplier hasRounds,
            Consumer<World> furnished) {
        this.logger = logger;
        this.scheduler = scheduler;
        this.messages = messages;
        this.enabled = enabled;
        this.hasRounds = hasRounds;
        this.raceWay = extension(Part.RACE_WAY, lobby -> {});
        this.rounds = extension(Part.ROUNDS, this::labelRounds);
        this.outerRing = extension(Part.OUTER_RING, lobby -> {
            if (LobbyExtension.isFinished(lobby, Part.OUTER_RING.key())) LobbyGenerator.openOuterDocks(lobby);
            joinGames(lobby);
        });
        this.trainingHall = extension(Part.TRAINING, lobby -> {
            labelTraining(lobby);
            furnished.accept(lobby);
            this.outerRing.start(lobby);
        });
        this.basesHall = extension(Part.BASES, this.trainingHall::start);
        this.tradeHall = extension(Part.TRADE, this.basesHall::start);
    }

    /** @param next on the global region, whether the part is there or not */
    private LobbyExtension extension(Part part, Consumer<World> next) {
        Map<BlockPos, List<String>> signs = part.blueprint().signs();
        return new LobbyExtension(
                this.logger,
                this.scheduler,
                this.enabled,
                new LobbyExtension.Plan(part.title, part.key(), lobby -> {
                    Map<BlockPos, String> before = lobby(key -> LobbyExtension.isFinished(lobby, key));
                    return new LobbyExtension.Layout(part.blueprint().onto(before), before);
                }),
                chunk -> label(signs, chunk),
                (lobby, isThere) -> this.scheduler.runGlobal(() -> next.accept(lobby)));
    }

    /**
     * What a lobby consists of, as far as the parts touch it: without the medical bay, which is inside of the ring.
     *
     * @param isThere whether something with this key has been added
     */
    static Map<BlockPos, String> lobby(Predicate<NamespacedKey> isThere) {
        Map<BlockPos, String> lobby = LobbyBlueprint.create();
        if (isThere.test(GamesCorner.RACES)) lobby = LobbyPart.changed(lobby, RaceCornerBlueprint.create());
        if (isThere.test(GamesCorner.TERRACE)) lobby = LobbyPart.changed(lobby, GamesCornerBlueprint.create());
        for (Part part : Part.values()) {
            if (isThere.test(part.key()))
                lobby = LobbyPart.changed(lobby, part.blueprint().onto(lobby));
        }
        return lobby;
    }

    Listener listener() {
        return this.tradeHall;
    }

    /** For lobbies that are loaded already. */
    void buildMissing() {
        this.tradeHall.buildMissing();
    }

    /** Once the corner of the games is there, or is known to stay away. From any thread. */
    public void joinGames(World lobby) {
        this.scheduler.runGlobal(() -> {
            if (!LobbyExtension.isFinished(lobby, GamesCorner.RACES)) return;
            this.rounds.start(lobby);
            joinRaces(lobby);
        });
    }

    /** Whatever comes last, the outer ring or the corner of the races. */
    private void joinRaces(World lobby) {
        boolean isPossible = LobbyExtension.isFinished(lobby, GamesCorner.RACES)
                && LobbyExtension.isFinished(lobby, Part.OUTER_RING.key());
        if (isPossible) this.raceWay.start(lobby);
    }

    /** The sign of the terrace says whether there are rounds already, also on one from before. On the global region. */
    private void labelRounds(World lobby) {
        if (!LobbyExtension.isFinished(lobby, Part.ROUNDS.key())) return;
        Component title = this.messages.text("space-station.rounds.title");
        List<Component> lines = this.hasRounds.getAsBoolean()
                ? List.of(title)
                : List.of(this.messages.text("space-station.rounds.soon"), title);
        Location place = LobbyGenerator.standing(lobby, RoundsBlueprint.SIGN);
        lobby.getChunkAtAsync(place)
                .thenAccept(chunk ->
                        this.scheduler.runAt(place, () -> LobbySigns.write(chunk, RoundsBlueprint.SIGN, lines)));
    }

    /** Rounds have been switched on or off. From any thread. */
    void labelRounds() {
        this.scheduler.runGlobal(() ->
                Bukkit.getWorlds().stream().filter(LobbyGenerator::isLobby).forEach(this::labelRounds));
    }

    /** The signs of a hall from the time before the tutorial still say that it is to come. On the global region. */
    private void labelTraining(World lobby) {
        if (!LobbyExtension.isFinished(lobby, Part.TRAINING.key())) return;
        Map<BlockPos, List<String>> signs = Part.TRAINING.blueprint().signs();
        signs.keySet().forEach(pos -> {
            Location place = LobbyGenerator.standing(lobby, pos);
            lobby.getChunkAtAsync(place)
                    .thenAccept(chunk -> this.scheduler.runAt(place, () -> label(Map.of(pos, signs.get(pos)), chunk)));
        });
    }

    /** @param signs the keys of their lines */
    private void label(Map<BlockPos, List<String>> signs, Chunk chunk) {
        signs.forEach((pos, lines) -> {
            List<Component> text =
                    lines.stream().map(line -> this.messages.text(line)).toList();
            LobbySigns.write(chunk, pos, text);
        });
    }
}
