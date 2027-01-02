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
package de.datenente.cyberente.space.rounds;

import de.datenente.cyberente.space.payments.Cashier.Outcome;
import de.datenente.cyberente.space.rooms.Room.Member;
import de.datenente.cyberente.space.stakes.GameId;
import de.datenente.cyberente.space.stakes.GameResult;
import de.datenente.cyberente.space.stakes.StakeKind;
import java.time.Duration;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import net.kyori.adventure.title.Title;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/**
 * One round from the moment its host starts it: everybody pays, comes into the game, hears the countdown and plays until
 * somebody has won. Before the go everybody who leaves gets the stake back, afterwards it stays in the pot. {@link #second} moves
 * it on. From any thread.
 */
final class Round {

    static final int MIN_PLAYERS = 2;

    private static final int COUNTDOWN = 5;

    /** Whoever is not there by then is not in it; the way through the dark takes a moment. */
    private static final int MAX_ARRIVAL = 20;

    private static final Title.Times COUNT_TIMES =
            Title.Times.times(Duration.ZERO, Duration.ofMillis(900), Duration.ofMillis(200));

    private static final Sound COUNT = sound("block.note_block.hat");
    private static final Sound GO = sound("block.note_block.pling");

    private enum Phase {
        PAYING,
        ARRIVING,
        COUNTDOWN,
        RUNNING,
        OVER
    }

    private final GameId id = GameId.next(StakeKind.ROUND);
    private final RoundSettings settings;
    private final RoundServices services;
    private final RoundBars bars;

    /** Everybody who wanted to play; they get to know how it ends. */
    private final Map<UUID, Member> members = new LinkedHashMap<>();

    /** Who still plays. */
    private final Set<UUID> playing = new HashSet<>();

    private final Set<UUID> arrived = new HashSet<>();

    private Phase phase = Phase.PAYING;

    /** Of this phase: how many have passed while they arrive, how many are left afterwards. */
    private int seconds;

    private @Nullable RoundScore score;
    private @Nullable CompletableFuture<RoundTask> task;

    Round(RoundSettings settings, List<Member> members, RoundServices services) {
        this.settings = settings;
        this.services = services;
        this.bars = new RoundBars(services);
        for (Member member : members) {
            this.members.put(member.id(), member);
            this.playing.add(member.id());
        }
    }

    private static Sound sound(String name) {
        return Sound.sound(Key.key(name), Sound.Source.MASTER, 1f, 1f);
    }

    // region State
    RoundSettings settings() {
        return this.settings;
    }

    synchronized boolean isPlaying(UUID player) {
        return this.playing.contains(player);
    }

    synchronized boolean isOver() {
        return this.phase == Phase.OVER;
    }

    boolean hasEmptyHands() {
        return this.settings.goal().about().hands() == RoundHands.EMPTY;
    }

    private RoundScore score() {
        return Objects.requireNonNull(this.score);
    }

    private RoundTask task() {
        return Objects.requireNonNull(this.task).join();
    }

    private List<UUID> inOrder(Set<UUID> some) {
        return this.members.keySet().stream().filter(some::contains).toList();
    }
    // endregion

    // region Before the go
    /** Takes the stakes, if there are any. */
    void start() {
        long stake = this.settings.stake();
        if (stake <= 0) {
            gather(Map.of());
            return;
        }
        this.services
                .stakes()
                .get()
                .collect(this.id, this.members.keySet(), stake)
                .thenAccept(this::gather)
                .exceptionally(this::fail);
    }

    /** @param payments what came of the stakes of everybody; empty if nobody has to pay */
    private synchronized void gather(Map<UUID, Outcome> payments) {
        if (this.phase != Phase.PAYING) return;
        payments.forEach((player, outcome) -> {
            if (outcome != Outcome.PAID) {
                String key = outcome == Outcome.NOT_ENOUGH ? "rounds.stake.too-little" : "rounds.stake.failed";
                if (this.playing.remove(player)) this.services.tell(List.of(player), key);
            } else if (!this.playing.contains(player)) {
                // Has left while it was booked
                giveBack(player);
            }
        });
        if (this.playing.size() < MIN_PLAYERS) {
            cancel("rounds.cancelled.too-few");
            return;
        }
        this.phase = Phase.ARRIVING;
        this.services.onEach(List.copyOf(this.playing), this::bring);
    }

    private void bring(Player player) {
        if (player.isDead() || player.isInsideVehicle()) {
            drop(player.getUniqueId(), "rounds.out.not-ready");
            return;
        }
        this.settings.mode().bring(player).whenComplete((isThere, error) -> {
            if (Boolean.TRUE.equals(isThere)) arrive(player.getUniqueId());
            else drop(player.getUniqueId(), "rounds.out.not-ready");
        });
    }

    private synchronized void arrive(UUID player) {
        if (this.playing.contains(player)) this.arrived.add(player);
    }

    private synchronized void drop(UUID player, String messageKey) {
        if (this.phase == Phase.ARRIVING && leave(player)) this.services.tell(List.of(player), messageKey);
    }

    private boolean isReady(UUID id) {
        Player player = this.services.online().apply(id);
        return player != null
                && this.arrived.contains(id)
                && this.settings.mode().isReady(player);
    }

    private void waitForAll() {
        List<UUID> late =
                this.playing.stream().filter(player -> !isReady(player)).toList();
        if (!late.isEmpty() && ++this.seconds < MAX_ARRIVAL) return;
        late.forEach(player -> drop(player, "rounds.out.not-ready"));
        if (this.playing.size() < MIN_PLAYERS) {
            cancel("rounds.cancelled.too-few");
            return;
        }
        this.phase = Phase.COUNTDOWN;
        this.seconds = COUNTDOWN;
        List<UUID> all = inOrder(this.playing);
        if (hasEmptyHands()) this.services.onEach(all, this::emptyHands);
        this.score = new RoundScore(this.settings.goal().about().rule(), all);
        List<Player> players = all.stream()
                .map(this.services.online())
                .filter(Objects::nonNull)
                .toList();
        this.task = this.settings.goal().begin(players, this.score);
    }

    /** On his thread. */
    private void emptyHands(Player player) {
        UUID id = player.getUniqueId();
        // Has left in the meantime: nobody would give them back at once
        if (!isPlaying(id)) return;
        if (this.services.things().putAway(player)) {
            this.services.messages().send(player, "rounds.hands.put-away");
        } else if (leave(id)) {
            this.services.messages().send(player, "rounds.out.not-ready");
        }
    }

    private void giveThingsBack(Collection<UUID> players) {
        if (hasEmptyHands()) this.services.onEach(players, this.services.things()::giveBack);
    }

    private void count() {
        if (this.playing.size() < MIN_PLAYERS) {
            cancel("rounds.cancelled.too-few");
            return;
        }
        if (this.seconds > 0) {
            title(Component.text(this.seconds--), COUNT);
            return;
        }
        CompletableFuture<RoundTask> chosen = Objects.requireNonNull(this.task);
        if (!chosen.isDone()) return;
        if (chosen.isCompletedExceptionally()) {
            fail(chosen.exceptionNow());
            return;
        }
        go();
    }

    private void title(Component text, Sound sound) {
        Title title = Title.title(text, Component.empty(), COUNT_TIMES);
        this.services.onEach(List.copyOf(this.playing), player -> {
            player.showTitle(title);
            player.playSound(sound);
        });
    }

    private void go() {
        this.phase = Phase.RUNNING;
        this.seconds = this.settings.goal().about().minutes() * 60;
        score().start();
        title(this.services.messages().text("rounds.go"), GO);
        Component text = this.services.messages().text("rounds.task", task().text());
        this.services.onEach(List.copyOf(this.playing), player -> player.sendMessage(text));
        if (this.settings.stake() > 0) this.services.tell(this.playing, "rounds.stay");
        look();
    }
    // endregion

    /** Called once a second, on the global region. */
    synchronized void second() {
        if (this.phase != Phase.OVER && !this.settings.mode().isOpen()) {
            cancel("rounds.cancelled.off");
            return;
        }
        switch (this.phase) {
            case ARRIVING -> waitForAll();
            case COUNTDOWN -> count();
            case RUNNING -> play();
            case PAYING, OVER -> {
                // Nothing to wait for with every second
            }
        }
    }

    // region Play
    private void play() {
        Optional<List<UUID>> winners = score().decide();
        this.seconds--;
        if (winners.isPresent()) {
            end(winners.get());
        } else if (this.seconds <= 0) {
            end(score().atTheEnd());
        } else {
            removeLosers();
            look();
        }
    }

    /** They may go where they want to, and into another round. */
    private void removeLosers() {
        List<UUID> losers =
                this.playing.stream().filter(player -> !score().canWin(player)).toList();
        for (UUID loser : losers) {
            this.playing.remove(loser);
            this.services.tell(List.of(loser), "rounds.out.lost");
            tellOthers("rounds.someone-out", nameOf(loser), score().left());
        }
        this.bars.hide(losers);
        giveThingsBack(losers);
    }

    private void look() {
        int left = this.seconds;
        int all = this.settings.goal().about().minutes() * 60;
        RoundTask chosen = task();
        this.services.onEach(
                List.copyOf(this.playing), player -> this.bars.show(player, chosen.look(player), left, all));
    }

    /**
     * Somebody does not want to play any more, or cannot.
     *
     * @return false if he does not play
     */
    synchronized boolean leave(UUID player) {
        if (this.phase == Phase.OVER || !this.playing.remove(player)) return false;
        if (this.score != null) this.score.leave(player);
        // It stays in the pot once they play
        if (this.phase != Phase.RUNNING) giveBack(player);
        this.bars.hide(List.of(player));
        giveThingsBack(List.of(player));
        tellOthers("rounds.someone-left", nameOf(player));
        return true;
    }

    private void giveBack(UUID player) {
        if (this.settings.stake() > 0) this.services.stakes().get().giveBack(this.id, player);
    }
    // endregion

    // region End
    private void end(List<UUID> winners) {
        close();
        if (this.settings.stake() > 0) {
            this.services.stakes().get().settle(this.id, GameResult.equal(winners), this::tellGains);
        }
        if (winners.isEmpty()) {
            tellAll("rounds.result.nobody");
            tellStakesAreBack();
            return;
        }
        List<Component> names = winners.stream()
                .<Component>map(winner -> Component.text(nameOf(winner)))
                .toList();
        tellAll(
                winners.size() == 1 ? "rounds.result.winner" : "rounds.result.several",
                Component.join(JoinConfiguration.commas(true), names));
    }

    /** It does not take place, or not any more: everybody gets the stake back. */
    synchronized void cancel(String messageKey) {
        if (this.phase == Phase.OVER) return;
        close();
        if (this.settings.stake() > 0) this.services.stakes().get().giveBackAll(this.id);
        tellAll(messageKey);
        tellStakesAreBack();
    }

    private @Nullable Void fail(Throwable error) {
        this.services.logger().log(Level.WARNING, "A round could not start", error);
        cancel("rounds.cancelled.error");
        return null;
    }

    private void close() {
        this.phase = Phase.OVER;
        List<UUID> last = List.copyOf(this.playing);
        this.bars.hide(last);
        this.playing.clear();
        giveThingsBack(last);
        if (this.task != null) this.task.thenAccept(RoundTask::end);
    }
    // endregion

    // region Tell
    private String nameOf(UUID player) {
        return this.members.get(player).name();
    }

    private void tellStakesAreBack() {
        if (this.settings.stake() > 0) tellAll("rounds.stakes-back");
    }

    private void tellAll(String key, Object... values) {
        this.services.tell(this.members.keySet(), key, values);
    }

    private void tellOthers(String key, Object... values) {
        this.services.tell(List.copyOf(this.playing), key, values);
    }

    /** Not every winner has to be online any more. */
    private void tellGains(Map<UUID, Long> gains) {
        Collection<UUID> winners = gains.keySet();
        this.services
                .money()
                .get()
                .ifPresent(money -> this.services.onEach(
                        winners,
                        player -> this.services
                                .messages()
                                .send(player, "rounds.gain", money.text(gains.get(player.getUniqueId())))));
    }
    // endregion
}
