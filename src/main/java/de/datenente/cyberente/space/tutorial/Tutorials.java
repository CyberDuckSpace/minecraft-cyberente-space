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
package de.datenente.cyberente.space.tutorial;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.lobby.LobbyGenerator;
import de.datenente.cyberente.space.lobby.LobbyHome;
import de.datenente.cyberente.space.modes.SpaceMode;
import de.datenente.cyberente.space.race.world.RaceGenerator;
import de.datenente.cyberente.space.tour.TourMemory;
import de.datenente.cyberente.space.tour.Tours;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Predicate;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;
import org.jspecify.annotations.Nullable;

/** Starts and ends the {@link TutorialRun}s, one for each player, and brings everybody back to where he was. */
final class Tutorials implements Tours<TutorialStop> {

    /** At the same time on the server. */
    private static final int MOST = 8;

    private final TutorialRun.Services services;
    private final SpaceMode mode;
    private final Predicate<Feature> isOn;
    private final Predicate<Player> isBedrock;
    private final BiConsumer<Player, List<TutorialStop>> onFinished;
    private final Map<UUID, TutorialRun> runs = new ConcurrentHashMap<>();

    /** @param onFinished who has reached the end of the main tutorial, and the stops of it he has not been at yet; on his thread */
    Tutorials(
            TutorialRun.Services services,
            SpaceMode mode,
            Predicate<Feature> isOn,
            Predicate<Player> isBedrock,
            BiConsumer<Player, List<TutorialStop>> onFinished) {
        this.services = services;
        this.mode = mode;
        this.isOn = isOn;
        this.isBedrock = isBedrock;
        this.onFinished = onFinished;
    }

    TourMemory<TutorialStop> memory() {
        return this.services.memory();
    }

    private Messages messages() {
        return this.services.messages();
    }

    private TaskScheduler scheduler() {
        return this.services.scheduler();
    }

    Optional<TutorialRun> of(Player player) {
        return Optional.ofNullable(this.runs.get(player.getUniqueId()));
    }

    @Override
    public boolean isGuiding(Player player) {
        return this.runs.containsKey(player.getUniqueId());
    }

    // region Start
    /** The stops there are at the moment in the station; none without one. On the global region. */
    private List<TutorialStop> stops(@Nullable World lobby) {
        if (lobby == null) return List.of();
        return this.services.memory().stops().stream()
                .filter(stop -> stop.feature().filter(this.isOn.negate()).isEmpty())
                .filter(stop -> stop.spot().isBuilt(lobby))
                .toList();
    }

    /** @param found gets them on the thread of the player, with the station; never an empty list */
    void findStops(Player player, BiConsumer<World, List<TutorialStop>> found) {
        World here = player.getWorld();
        this.scheduler().runGlobal(() -> {
            World lobby =
                    LobbyGenerator.isLobby(here) ? here : LobbyHome.lobby().orElse(null);
            List<TutorialStop> stops = stops(lobby);
            Runnable tell = () -> {
                if (stops.isEmpty()) this.messages().send(player, "tutorial.no-station");
                else found.accept(lobby, stops);
            };
            this.scheduler().runOn(player, tell, null);
        });
    }

    /**
     * One of the side alone; otherwise the main tutorial, all of it if none is left from there on.
     *
     * @param stops those there are at the moment
     */
    static List<TutorialStop> from(@Nullable TutorialStop first, List<TutorialStop> stops) {
        if (first != null && first.isSide() && stops.contains(first)) return List.of(first);
        List<TutorialStop> main = main(stops);
        if (first == null || first.isSide()) return main;
        List<TutorialStop> rest =
                main.stream().filter(stop -> stop.compareTo(first) >= 0).toList();
        return rest.isEmpty() ? main : rest;
    }

    static List<TutorialStop> mainFirst(List<TutorialStop> stops) {
        return stops.stream().sorted(Comparator.comparing(TutorialStop::isSide)).toList();
    }

    private static List<TutorialStop> main(List<TutorialStop> stops) {
        return stops.stream().filter(stop -> !stop.isSide()).toList();
    }

    @Override
    public void start(Player player, @Nullable TutorialStop first) {
        if (isGuiding(player) || !mayStart(player)) return;
        findStops(player, (lobby, stops) -> {
            if (!isGuiding(player) && mayStart(player)) begin(player, lobby, first, stops);
        });
    }

    /** He gets to know it if he cannot. */
    private boolean mayStart(Player player) {
        String problem = problem(player);
        if (problem != null) this.messages().send(player, problem);
        return problem == null;
    }

    private @Nullable String problem(Player player) {
        if (!this.mode.hasTrade(player)) return "mode.only-space";
        boolean isElsewhere = player.isDead()
                || player.getGameMode() == GameMode.SPECTATOR
                || RaceGenerator.isRaceWorld(player.getWorld());
        if (isElsewhere || BeforeTutorial.isAway(player)) return "tutorial.not-now";
        return this.runs.size() >= MOST ? "tutorial.busy" : null;
    }

    /** @param all stops there are at the moment */
    private void begin(Player player, World lobby, @Nullable TutorialStop first, List<TutorialStop> all) {
        BeforeTutorial.rememberPlace(player);
        List<TutorialStop> chosen = from(first, all);
        TutorialStop goesOnAt = this.services.memory().next(player).orElse(null);
        Consumer<TutorialRun.End> onEnd = chosen.getFirst().isSide()
                ? how -> endedSide(player, how, goesOnAt)
                : how -> endedMain(player, how, main(all));
        TutorialRun run = new TutorialRun(this.services, player, lobby, chosen, !this.isBedrock.test(player), onEnd);
        this.runs.put(player.getUniqueId(), run);
        this.messages().send(player, this.isBedrock.test(player) ? "tutorial.how-to.bedrock" : "tutorial.how-to.java");
        run.start();
    }
    // endregion

    // region End
    @Override
    public void skip(Player player, TutorialStop stop) {
        of(player)
                .filter(run -> run.skip(stop))
                .ifPresent(run -> this.messages().send(player, "tutorial.skipped"));
    }

    @Override
    public void stop(Player player) {
        of(player).ifPresent(run -> run.end(TutorialRun.End.STOPPED));
    }

    /** @param goesOnAt where he is in the main tutorial; null if nothing is left there */
    private void endedSide(Player player, TutorialRun.End how, @Nullable TutorialStop goesOnAt) {
        if (goesOnAt == null) this.services.memory().finish(player);
        else this.services.memory().setNext(player, goesOnAt.id());
        ended(player, how, () -> this.messages().send(player, "tutorial.side-finished"));
    }

    private void endedMain(Player player, TutorialRun.End how, List<TutorialStop> stops) {
        ended(player, how, () -> {
            this.services.memory().finish(player);
            this.messages().send(player, "tutorial.finished");
            this.onFinished.accept(player, this.services.seen().missing(player, stops));
        });
    }

    /** @param onFinished what comes before he is brought back */
    private void ended(Player player, TutorialRun.End how, Runnable onFinished) {
        this.runs.remove(player.getUniqueId());
        LentItems.takeBack(player);
        switch (how) {
            case FINISHED -> {
                onFinished.run();
                bringBack(player);
            }
            case STOPPED -> {
                this.messages().send(player, "tutorial.stopped");
                bringBack(player);
            }
            case LEFT -> {
                this.messages().send(player, "tutorial.stopped");
                release(player);
            }
        }
    }

    /** He plays as before, but stays where he is. */
    void release(Player player) {
        BeforeTutorial.land(player);
        BeforeTutorial.forgetPlace(player);
    }

    /** To where he was before; the dead have to respawn first. */
    void bringBack(Player player) {
        Location home = BeforeTutorial.place(player).orElse(null);
        if (home == null || player.isDead()) {
            release(player);
            return;
        }
        this.services
                .fade()
                .depart(player, home, () -> travel(player, home))
                .whenComplete((isBack, error) ->
                        // Who has left the server meanwhile comes back with the next join
                        this.scheduler().runOn(player, () -> release(player), null));
    }

    private static CompletableFuture<Boolean> travel(Player player, Location home) {
        player.leaveVehicle();
        return player.teleportAsync(home, TeleportCause.PLUGIN);
    }

    /**
     * He leaves the server or the world, or dies: nobody can bring him anywhere now. Without a word; also while he is on the way
     * back.
     */
    void interrupt(Player player) {
        TutorialRun run = this.runs.remove(player.getUniqueId());
        if (run != null) run.abandon();
        LentItems.takeBack(player);
        BeforeTutorial.land(player);
    }

    /**
     * The plugin stops, on the main thread of Paper: everybody is back at once. On Folia nobody can be moved then, so they come
     * back with the next join.
     */
    void close(boolean isFolia) {
        if (isFolia) return;
        for (Player player : this.services.plugin().getServer().getOnlinePlayers()) {
            if (!BeforeTutorial.isAway(player)) continue;
            interrupt(player);
            player.leaveVehicle();
            // From a flight, Core lets him play as before when it stops
            if (player.getGameMode() == GameMode.SPECTATOR) player.setSpectatorTarget(null);
            BeforeTutorial.place(player).ifPresent(home -> {
                if (player.teleport(home, TeleportCause.PLUGIN)) BeforeTutorial.forgetPlace(player);
            });
        }
    }
    // endregion
}
