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

import static de.datenente.cyberente.servertest.ServerTestPlugin.await;
import static de.datenente.cyberente.servertest.ServerTestPlugin.eventually;
import static de.datenente.cyberente.servertest.ServerTestPlugin.isTrue;

import de.datenente.cyberente.core.CyberEnteCore;
import de.datenente.cyberente.space.lobby.GamesCorner;
import de.datenente.cyberente.space.payments.Cashier;
import de.datenente.cyberente.space.payments.Cashier.Outcome;
import de.datenente.cyberente.space.race.money.PotShares;
import de.datenente.cyberente.space.race.track.Course;
import de.datenente.cyberente.space.race.track.Track;
import de.datenente.cyberente.space.race.track.TrackBlueprint;
import de.datenente.cyberente.space.race.track.TrackLength;
import de.datenente.cyberente.space.race.track.TrackPlan;
import de.datenente.cyberente.space.race.world.TrackSite;
import de.datenente.cyberente.space.race.world.TrackYard;
import de.datenente.cyberente.space.stakes.GameId;
import de.datenente.cyberente.space.stakes.GameResult;
import de.datenente.cyberente.space.stakes.StakeDatabase;
import de.datenente.cyberente.space.stakes.StakeKind;
import de.datenente.cyberente.space.stakes.Stakes;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.bukkit.Difficulty;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Marker;
import org.bukkit.entity.TextDisplay;
import org.bukkit.plugin.java.JavaPlugin;

/** The world of the races, their tracks, the corner in the lobby and the stakes. Nobody drives. */
final class RaceChecks {

    private static final String WORLD = "space_races";

    /** See RaceWorld. */
    private static final String MARK = "cyberente-races";

    private static final String BUILDS = "every course is built and removed without anything left";

    private static final long STAKE = 100;

    private final SpaceServerTest server;

    RaceChecks(SpaceServerTest server) {
        this.server = server;
    }

    void switched(String lobby) {
        if (SpaceServerTest.FOLIA) {
            this.server.skip("races and their corner in the lobby", "Folia cannot make the race world");
            this.server.check(BUILDS, () -> builds(SpaceServerTest.world(SpaceServerTest.RACES)));
            return;
        }
        this.server.check("without the switch there are no races", () -> {
            isTrue(!this.server.isUsable("race") && !this.server.isUsable("game race"), "the command is usable");
            isTrue(world() == null, "there is a race world");
        });
        this.server.check("a folder with the name of the race world that is not ours stays", this::sparesOthers);
        this.server.check("the races are switched on", () -> {
            this.server.answer("space features enable races");
            eventually(() -> world() != null, "no race world");
            isTrue(this.server.isUsable("game race"), "/game race is not usable");
            isTrue(this.server.isUsable("race"), "/race from before does not work any more");
            World world = world();
            isTrue(world.getDifficulty() == Difficulty.PEACEFUL, "monsters");
            isTrue(Files.exists(folder().resolve(MARK)), "no mark");
            isTrue(!SpaceServerTest.worlds().contains(WORLD), "it is in worlds.json");
        });
        this.server.check(BUILDS, () -> builds(world()));
        this.server.check("the lobby gets its corner with a car and the best times", () -> corner(lobby));
        this.server.check(
                "Turbo stands in the games corner", () -> new GameChecks(this.server).host(lobby, 2, "turbo"));
        this.server.check("switching cars off and on leaves one car in the corner", () -> switchesCars(lobby));
        this.server.check("the races are switched off", () -> {
            this.server.answer("space features disable races");
            eventually(() -> world() == null, "the race world stays");
            eventually(() -> Files.notExists(folder()), "the folder of the race world stays");
            isTrue(!this.server.isUsable("race") && !this.server.isUsable("game race"), "the command is usable");
            Location car = GamesCorner.car(SpaceServerTest.world(lobby));
            BaseChecks.patiently(() -> this.server.at(car, () -> things(car)) == 0, "the car or a board stays");
        });
    }

    /** Something of an admin: it is neither used nor deleted. */
    private void sparesOthers() throws Exception {
        Path file = folder().resolve("own.txt");
        Files.createDirectories(folder());
        Files.writeString(file, "mine");
        this.server.answer("space features enable races");
        eventually(
                () -> Files.readString(Path.of("logs/latest.log")).contains("there is another world with the name"),
                "nobody says why there are no races");
        this.server.answer("space features disable races");
        isTrue(world() == null, "it was used");
        isTrue(Files.readString(file).equals("mine"), "it has changed");
        Files.delete(file);
        Files.delete(folder());
    }

    private Path folder() {
        return this.server
                .getServer()
                .getLevelDirectory()
                .resolve("dimensions")
                .resolve(NamespacedKey.MINECRAFT)
                .resolve(WORLD);
    }

    private World world() throws Exception {
        return this.server.onServer(() -> SpaceServerTest.world(WORLD));
    }

    // region Tracks
    private void builds(World world) throws Exception {
        TrackYard yard = new TrackYard(
                this.server.getLogger(),
                JavaPlugin.getPlugin(CyberEnteCore.class).getTaskScheduler(),
                () -> Optional.of(world));
        // All at once, as with several races
        List<Built> all = new ArrayList<>();
        for (TrackLength length : TrackLength.values()) {
            Track track = TrackBlueprint.create(TrackPlan.USUAL.with(length));
            TrackSite site = yard.take().orElseThrow();
            all.add(new Built(length, site, track, yard.build(site, track)));
        }
        ready(all.stream().map(Built::done).toList(), "the courses are not built");
        for (Built built : all) {
            Location start = built.start();
            isTrue(this.server.at(start, () -> isRoad(start)), "no road at the start of " + built.length());
        }
        List<CompletableFuture<Void>> removed = all.stream()
                .map(built -> yard.remove(built.site(), built.track()))
                .toList();
        ready(removed, "the courses are not removed");
        for (Built built : all) {
            Location start = built.start();
            isTrue(
                    this.server.at(
                            start,
                            () -> start.clone().subtract(0, 1, 0).getBlock().getType() == Material.AIR),
                    "blocks of " + built.length() + " stay");
        }
    }

    private void ready(List<CompletableFuture<Void>> work, String otherwise) throws Exception {
        this.server.built(() -> work.stream().allMatch(CompletableFuture::isDone), otherwise);
        for (CompletableFuture<Void> done : work) await(done);
    }

    private record Built(TrackLength length, TrackSite site, Track track, CompletableFuture<Void> done) {

        Location start() {
            return this.site.place(this.track.grid().getFirst());
        }
    }

    private static boolean isRoad(Location start) {
        return start.getBlock().isPassable()
                && start.clone().subtract(0, 1, 0).getBlock().getType().isSolid();
    }
    // endregion

    // region Lobby
    private void corner(String lobby) throws Exception {
        World world = SpaceServerTest.world(lobby);
        Location car = GamesCorner.car(world);
        this.server.onServer(() -> {
            world.setChunkForceLoaded(car.getBlockX() >> 4, car.getBlockZ() >> 4, true);
            // They are not put at the edge of the loaded chunks
            for (Location board : GamesCorner.boards(world)) {
                world.setChunkForceLoaded(board.getBlockX() >> 4, board.getBlockZ() >> 4, true);
            }
            return true;
        });
        BaseChecks.patiently(
                () -> this.server.at(car, () -> things(car)) > Course.values().length, "no car or not all boards");
        List<Float> yaws = this.server.at(
                car,
                () -> world.getNearbyEntitiesByType(Marker.class, car, 1).stream()
                        .map(Marker::getYaw)
                        .toList());
        // As at the start of a race
        isTrue(yaws.contains(car.getYaw()), "the car looks to " + yaws + " instead of " + car.getYaw());
    }

    /** Off and on faster than the corner looks after its things, so the car comes back without it. */
    private void switchesCars(String lobby) throws Exception {
        Location car = GamesCorner.car(SpaceServerTest.world(lobby));
        int one = cars(car);
        this.server.space("disable cars");
        eventually(() -> cars(car) == 0, "still a car");
        this.server.space("enable cars");
        eventually(() -> cars(car) > 0, "no car any more");
        BaseChecks.patiently(() -> cars(car) == one, "more than one car");
        // The corner looks every five seconds
        Thread.sleep(6000);
        isTrue(cars(car) == one, "parts of cars in the corner: " + cars(car) + " instead of " + one);
    }

    private int cars(Location place) throws Exception {
        return this.server.at(
                place, () -> place.getNearbyEntitiesByType(Interaction.class, 3).size());
    }

    /** Boards, and what a click on the car hits. */
    private static int things(Location car) {
        return car.getWorld().getNearbyEntitiesByType(TextDisplay.class, car, 6).size()
                + car.getWorld()
                        .getNearbyEntitiesByType(Interaction.class, car, 3)
                        .size();
    }
    // endregion

    // region Money
    void database(TradeWorld world) {
        this.server.check("a pot is paid once, and to those who arrived", () -> settles(world));
        this.server.check("stakes come back after a crash, once", () -> crashes(world));
    }

    private static Stakes stakes(TradeWorld world) {
        Cashier cashier = world.cashier(TradeWorld.SERVER_A);
        return new Stakes(new StakeDatabase(world.database, cashier.payouts(), world.clock), cashier);
    }

    private static GameId paid(Stakes stakes, List<UUID> players) throws Exception {
        GameId race = GameId.next(StakeKind.RACE);
        Map<UUID, Outcome> outcomes = await(stakes.collect(race, players, STAKE));
        isTrue(outcomes.values().stream().allMatch(Outcome.PAID::equals), outcomes.toString());
        return race;
    }

    private static void settles(TradeWorld world) throws Exception {
        List<UUID> players = List.of(world.player(STAKE), world.player(STAKE));
        Stakes stakes = stakes(world);
        GameId race = paid(stakes, players);
        await(stakes.settle(race, new GameResult(players, PotShares.among(2), 0), gains -> {}));
        await(stakes.goOn());
        await(stakes(world).goOn());
        balances(world, players, 140, 60);
    }

    private static void crashes(TradeWorld world) throws Exception {
        List<UUID> players = List.of(world.player(STAKE), world.player(STAKE));
        paid(stakes(world), players);
        balances(world, players, 0, 0);
        // As after a restart: nobody knows the race any more
        await(stakes(world).goOn());
        await(stakes(world).goOn());
        balances(world, players, STAKE, STAKE);
    }

    private static void balances(TradeWorld world, List<UUID> players, long first, long second) throws Exception {
        List<Long> have = List.of(world.balance(players.getFirst()), world.balance(players.getLast()));
        isTrue(have.equals(List.of(first, second)), have.toString());
    }
    // endregion
}
