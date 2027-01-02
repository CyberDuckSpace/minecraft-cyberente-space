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
package de.datenente.cyberente.space.race.run;

import de.datenente.cyberente.scheduler.TaskHandle;
import de.datenente.cyberente.space.race.money.PotShares;
import de.datenente.cyberente.space.race.money.PrizeMoney;
import de.datenente.cyberente.space.race.room.RaceRoom.Member;
import de.datenente.cyberente.space.race.room.RaceSettings;
import de.datenente.cyberente.space.race.run.Standings.Finish;
import de.datenente.cyberente.space.race.track.Course;
import de.datenente.cyberente.space.race.track.Track;
import de.datenente.cyberente.space.race.world.TrackSite;
import de.datenente.cyberente.space.stakes.GameId;
import de.datenente.cyberente.space.stakes.GameResult;
import de.datenente.cyberente.space.stakes.StakeKind;
import java.time.Duration;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/**
 * One race from the moment its host starts it: everybody comes to the grid, the countdown, the drive and the result. The
 * {@link Racer racers} drive on threads of their own, everything for all of them is on the global region.
 */
final class Race {

    /** The colours of the cars, in the order of the grid. */
    private static final List<String> COLORS =
            List.of("red", "blue", "yellow", "lime", "orange", "purple", "white", "black");

    private static final int COUNTDOWN = 5;
    private static final long SECOND = 20L;

    /** Whoever is not there by then is slow or stuck. */
    private static final int MAX_ENTER_SECONDS = 20;

    /** For the others after the first one has arrived. */
    static final int LAST_SECONDS = 60;

    /** Nobody stays longer in the world of a race that is over. */
    private static final long LEAVE_SECONDS = 30;

    private static final Title.Times COUNT_TIMES =
            Title.Times.times(Duration.ZERO, Duration.ofMillis(900), Duration.ofMillis(200));

    private enum Phase {
        PREPARING,
        RUNNING,
        OVER
    }

    private final GameId id = GameId.next(StakeKind.RACE);
    private final RaceSettings settings;
    private final boolean isAlone;
    private final TrackSite site;
    private final RaceServices services;

    /** Everybody who wanted to drive, in the order of the grid; they get to know how it ends. */
    private final Map<UUID, Member> members = new LinkedHashMap<>();

    /** Those who said before the start that they do not come. */
    private final Collection<UUID> absent = ConcurrentHashMap.newKeySet();

    private final Map<UUID, Racer> racers = new ConcurrentHashMap<>();
    private final AtomicReference<Phase> phase = new AtomicReference<>(Phase.PREPARING);
    private final CompletableFuture<Void> over = new CompletableFuture<>();

    private volatile @Nullable Track track;
    /** How many drove off. */
    private volatile int started;

    private volatile Standings standings = new Standings(List.of());

    Race(List<Member> members, RaceSettings settings, TrackSite site, RaceServices services) {
        members.forEach(member -> this.members.put(member.id(), member));
        this.isAlone = members.size() == 1;
        this.settings = settings;
        this.site = site;
        this.services = services;
    }

    // region State
    GameId id() {
        return this.id;
    }

    RaceSettings settings() {
        return this.settings;
    }

    TrackSite site() {
        return this.site;
    }

    /** Only once the race {@link #begin begins}. */
    Track track() {
        Track built = this.track;
        if (built == null) throw new IllegalStateException("the track is not built yet");
        return built;
    }

    Collection<UUID> members() {
        return this.members.keySet();
    }

    boolean isRunning() {
        return this.phase.get() == Phase.RUNNING;
    }

    /** Ends when nobody is on the track any more. */
    CompletableFuture<Void> whenOver() {
        return this.over;
    }

    int place(UUID player) {
        return this.standings.place(player);
    }

    int drivers() {
        return this.standings.count();
    }

    void report(UUID player, double score) {
        this.standings.update(player, score);
    }
    // endregion

    // region Start
    /** They could not pay, or do not want to any more. Before {@link #begin}. */
    void exclude(UUID player) {
        this.absent.add(player);
    }

    private boolean isTooFew(long drivers) {
        return drivers < (this.isAlone ? 1 : 2);
    }

    /** The track is there. On the global region. */
    void begin(Track built) {
        if (this.phase.get() != Phase.PREPARING) return;
        this.track = built;
        int place = 0;
        for (UUID id : this.members.keySet()) {
            Player player = Bukkit.getPlayer(id);
            if (player == null || this.absent.contains(id)) {
                // Also if it was paid after they had left
                this.services.stakes().giveBack(this.id, id);
                continue;
            }
            Racer racer =
                    new Racer(player, this, this.services, built.grid().get(place), COLORS.get(place % COLORS.size()));
            place++;
            this.racers.put(id, racer);
        }
        for (Racer racer : List.copyOf(this.racers.values())) {
            Runnable quit = racer::onQuit;
            if (this.services.scheduler().runOn(racer.player(), racer::enter, quit) == null) quit.run();
        }
        int[] seconds = {0};
        this.services.scheduler().runGlobalTimer(timer -> waitForAll(timer, ++seconds[0]), SECOND, SECOND);
    }

    private void waitForAll(TaskHandle timer, int seconds) {
        if (this.phase.get() != Phase.PREPARING) {
            timer.cancel();
            return;
        }
        boolean isComplete = this.racers.values().stream().noneMatch(Racer::isEntering);
        if (!isComplete && seconds < MAX_ENTER_SECONDS) return;
        timer.cancel();
        this.racers.values().stream().filter(Racer::isEntering).forEach(racer -> racer.leaveLater(Exit.NOT_READY));
        int[] left = {COUNTDOWN};
        this.services.scheduler().runGlobalTimer(count -> count(count, left[0]--), 1L, SECOND);
    }

    private void count(TaskHandle timer, int left) {
        if (this.phase.get() != Phase.PREPARING) {
            timer.cancel();
            return;
        }
        List<Racer> ready =
                this.racers.values().stream().filter(Racer::isDriving).toList();
        if (isTooFew(ready.size())) {
            timer.cancel();
            cancel("race.cancelled.too-few");
            return;
        }
        if (left > 0) {
            title(ready, Component.text(left), Sound.BLOCK_NOTE_BLOCK_HAT);
            return;
        }
        timer.cancel();
        this.started = ready.size();
        this.standings = new Standings(
                ready.stream().map(racer -> racer.player().getUniqueId()).toList());
        if (!this.phase.compareAndSet(Phase.PREPARING, Phase.RUNNING)) return;
        title(ready, this.services.messages().text("race.go"), Sound.BLOCK_NOTE_BLOCK_PLING);
        // Somebody may have left at the same moment
        this.racers.values().stream()
                .filter(racer -> !racer.isDriving())
                .forEach(racer -> this.standings.remove(racer.player().getUniqueId()));
        endIfOver();
    }

    private void title(List<Racer> receivers, Component text, Sound sound) {
        Title title = Title.title(text, Component.empty(), COUNT_TIMES);
        for (Racer racer : receivers) {
            Player player = racer.player();
            this.services
                    .scheduler()
                    .runOn(
                            player,
                            () -> {
                                player.showTitle(title);
                                player.playSound(player, sound, 1f, 1f);
                            },
                            null);
        }
    }
    // endregion

    // region Drive
    /** From the thread of the racer. */
    void arrived(Racer racer, double ticks, long bestLap) {
        Player player = racer.player();
        UUID id = player.getUniqueId();
        boolean isFirst = this.standings.finished().isEmpty();
        this.standings.finish(id, ticks);
        this.services
                .messages()
                .send(
                        player,
                        this.isAlone ? "race.finish.alone" : "race.finish.place",
                        RaceClock.show(RaceClock.millis(ticks)),
                        RaceClock.show(bestLap),
                        place(id));
        track().plan().course().ifPresent(course -> save(course, player, bestLap));
        if (isFirst && !this.standings.isOver()) {
            tellAll("race.first", player.getName(), LAST_SECONDS);
            this.services.scheduler().runGlobalLater(this::stopLate, LAST_SECONDS * SECOND);
        }
        endIfOver();
    }

    private void save(Course course, Player player, long bestLap) {
        this.services
                .times()
                .add(course, player.getUniqueId(), player.getName(), bestLap)
                .thenAccept(isBest -> {
                    if (!isBest) return;
                    this.services
                            .scheduler()
                            .runOn(
                                    player,
                                    () -> this.services.messages().send(player, "race.record", RaceClock.show(bestLap)),
                                    null);
                });
    }

    private void stopLate() {
        if (isRunning()) this.racers.values().forEach(racer -> racer.leaveLater(Exit.LATE));
    }

    /** From the thread of the racer. Before the start they get their stake back, later it stays in the pot. */
    void left(Racer racer) {
        UUID id = racer.player().getUniqueId();
        if (this.phase.get() == Phase.PREPARING) this.services.stakes().giveBack(this.id, id);
        this.standings.remove(id);
        endIfOver();
    }

    /** Somebody does not want to drive any more. From any thread. */
    void leave(UUID player, Exit reason) {
        Racer racer = this.racers.get(player);
        if (racer != null) {
            racer.leaveLater(reason);
            return;
        }
        exclude(player);
        this.services.stakes().giveBack(this.id, player);
    }

    @Nullable Racer racer(UUID player) {
        return this.racers.get(player);
    }
    // endregion

    // region End
    private void endIfOver() {
        if (this.standings.isOver() && this.phase.compareAndSet(Phase.RUNNING, Phase.OVER)) end();
    }

    private void end() {
        List<Finish> ranking = this.standings.finished();
        if (!this.isAlone) {
            List<UUID> arrived = ranking.stream().map(Finish::player).toList();
            boolean hasMoney = this.services.cashier().money().isPresent();
            double blocks = track().line().length() * this.settings.laps();
            long prize = hasMoney ? PrizeMoney.of(blocks, arrived.size()) : 0;
            GameResult result = new GameResult(arrived, PotShares.among(this.started), prize);
            this.services.stakes().settle(this.id, result, this::tellGains);
            tellResult(ranking);
        }
        empty();
    }

    /** From any thread. It does not take place, or not any more: everybody gets their stake back. */
    void cancel(String messageKey) {
        if (this.phase.getAndSet(Phase.OVER) == Phase.OVER) return;
        this.services.stakes().giveBackAll(this.id);
        tellAll(messageKey);
        this.racers.values().forEach(racer -> racer.leaveLater(Exit.CANCELLED));
        empty();
    }

    private void empty() {
        CompletableFuture<?>[] all =
                this.racers.values().stream().map(Racer::whenGone).toArray(CompletableFuture<?>[]::new);
        CompletableFuture.allOf(all)
                .completeOnTimeout(null, LEAVE_SECONDS, TimeUnit.SECONDS)
                .whenComplete((ignored, error) -> this.over.complete(null));
    }
    // endregion

    // region Tell
    private void tellResult(List<Finish> ranking) {
        if (ranking.isEmpty()) {
            tellAll("race.result.nobody");
            return;
        }
        Component result = this.services.messages().text("race.result.title");
        for (int place = 0; place < ranking.size(); place++) {
            Finish finish = ranking.get(place);
            result = result.appendNewline()
                    .append(this.services
                            .messages()
                            .text(
                                    "race.result.row",
                                    place + 1,
                                    this.members.get(finish.player()).name(),
                                    RaceClock.show(RaceClock.millis(finish.ticks()))));
        }
        Component text = result;
        forEach(this.members.keySet(), player -> player.sendMessage(text));
    }

    private void tellGains(Map<UUID, Long> gains) {
        this.services
                .cashier()
                .money()
                .ifPresent(money -> forEach(
                        gains.keySet(),
                        player -> this.services
                                .messages()
                                .send(player, "race.gain", money.text(gains.get(player.getUniqueId())))));
    }

    private void tellAll(String key, Object... values) {
        forEach(this.members.keySet(), player -> this.services.messages().send(player, key, values));
    }

    private void forEach(Collection<UUID> receivers, Consumer<Player> action) {
        this.services.scheduler().runGlobal(() -> {
            for (UUID id : receivers) {
                Player player = Bukkit.getPlayer(id);
                if (player != null) action.accept(player);
            }
        });
    }
    // endregion
}
