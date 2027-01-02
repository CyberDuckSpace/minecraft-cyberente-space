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

import de.datenente.cyberente.space.rooms.Room;
import de.datenente.cyberente.space.rooms.Room.Member;
import de.datenente.cyberente.space.rooms.Rooms;
import de.datenente.cyberente.space.rooms.Rooms.Joining;
import de.datenente.cyberente.space.worlds.WorldChangedEvent;
import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

/**
 * All rounds of this server, from the one who opens it over those who come along to its end. What they are about is only known by the
 * {@link RoundMode}s and their {@link RoundGoal}s. What players ask for comes on their threads.
 */
public final class Rounds implements Listener {

    /** Nobody waits longer for a host who does not start. */
    private static final Duration MAX_WAIT = Duration.ofMinutes(10);

    private static final int SECOND = 20;

    private final RoundServices services;
    private final Clock clock;
    private final Rooms<RoundSettings> rooms = new Rooms<>();
    private final List<Round> running = new CopyOnWriteArrayList<>();

    Rounds(RoundServices services, Clock clock) {
        this.services = services;
        this.clock = clock;
    }

    void start() {
        this.services.scheduler().runGlobalTimer(timer -> second(), SECOND, SECOND);
    }

    void second() {
        this.running.forEach(Round::second);
        this.running.removeIf(Round::isOver);
        this.rooms.expire(this.clock.instant(), MAX_WAIT).forEach(room -> tell(room, "rounds.room.old"));
        this.rooms
                .closeIf(room -> !room.settings().mode().isOpen())
                .forEach(room -> tell(room, "rounds.cancelled.off"));
    }

    // region Look
    /** The one a player waits in. */
    Optional<Room<RoundSettings>> waitingIn(UUID player) {
        return this.rooms.of(player);
    }

    boolean isPlaying(UUID player) {
        return roundOf(player).isPresent();
    }

    boolean hasEmptyHands(UUID player) {
        return roundOf(player).filter(Round::hasEmptyHands).isPresent();
    }

    private Optional<Round> roundOf(UUID player) {
        return this.running.stream().filter(round -> round.isPlaying(player)).findFirst();
    }

    /** Those a player may come along with, oldest first. */
    List<Room<RoundSettings>> openFor(Player player) {
        return this.rooms.openFor(player.getUniqueId()).stream()
                .filter(room -> player.hasPermission(room.settings().mode().permission()))
                .toList();
    }

    /** All that wait for players, oldest first. */
    List<Room<RoundSettings>> open() {
        return this.rooms.all();
    }
    // endregion

    // region Before the start
    private static Member member(Player player) {
        return new Member(player.getUniqueId(), player.getName());
    }

    /** Whether somebody plays already; they get to know it. */
    private boolean isBusy(Player player) {
        if (!isPlaying(player.getUniqueId())) return false;
        this.services.messages().send(player, "rounds.still-playing");
        return true;
    }

    /** @return whether they wait there now */
    boolean open(Player host, RoundSettings settings) {
        if (isBusy(host)) return false;
        boolean isOpen =
                this.rooms.open(member(host), settings, this.clock.instant()).isPresent();
        if (!isOpen) this.services.messages().send(host, "rounds.room.already-waiting");
        return isOpen;
    }

    /** @return whether they wait there now */
    boolean join(Player player, UUID id) {
        if (isBusy(player)) return false;
        Joining joining = this.rooms.join(id, member(player));
        switch (joining) {
            case JOINED ->
                this.rooms
                        .find(id)
                        .ifPresent(room -> tell(
                                room,
                                "rounds.room.joined",
                                player.getName(),
                                room.members().size()));
            case FULL -> this.services.messages().send(player, "rounds.room.full");
            case ELSEWHERE -> this.services.messages().send(player, "rounds.room.already-waiting");
            // Everybody may come along, so nobody is not invited
            case GONE, NOT_INVITED -> this.services.messages().send(player, "rounds.room.gone");
        }
        return joining == Joining.JOINED;
    }

    /** @return false if they do not wait for a round */
    public boolean leaveRoom(Player player) {
        boolean waited = leaveSilently(player);
        if (waited) this.services.messages().send(player, "rounds.room.left");
        return waited;
    }

    private boolean leaveSilently(Player player) {
        Optional<Rooms.Leaving<RoundSettings>> leaving = this.rooms.leave(player.getUniqueId());
        leaving.ifPresent(left -> {
            Room<RoundSettings> rest = left.after();
            if (rest == null) return;
            if (left.hasNewHost())
                tell(rest, "rounds.room.new-host", player.getName(), rest.host().name());
            else tell(rest, "rounds.someone-left", player.getName());
        });
        return leaving.isPresent();
    }

    /** Everybody who waits plays. */
    void start(Player host) {
        Optional<Room<RoundSettings>> waiting =
                waitingIn(host.getUniqueId()).filter(room -> room.isHost(host.getUniqueId()));
        if (waiting.isPresent() && waiting.get().members().size() < Round.MIN_PLAYERS) {
            this.services.messages().send(host, "rounds.room.alone");
            return;
        }
        Optional<Room<RoundSettings>> started = this.rooms.start(host.getUniqueId());
        if (started.isEmpty()) {
            this.services.messages().send(host, "rounds.room.gone");
            return;
        }
        Round round = new Round(started.get().settings(), started.get().members(), this.services);
        this.running.add(round);
        round.start();
    }
    // endregion

    // region Leave
    /** Out of the round he plays; he stays where he is. */
    void giveUp(Player player) {
        if (leaveRound(player)) this.services.messages().send(player, "rounds.out.left");
    }

    private boolean leaveRound(Player player) {
        return roundOf(player.getUniqueId())
                .filter(round -> round.leave(player.getUniqueId()))
                .isPresent();
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        leaveSilently(event.getPlayer());
        leaveRound(event.getPlayer());
    }

    /** Whoever leaves the game gives up. */
    @EventHandler
    public void onChangedWorld(WorldChangedEvent event) {
        Player player = event.getPlayer();
        boolean isAway = roundOf(player.getUniqueId())
                .filter(round -> !round.settings().mode().isHere(player.getWorld()))
                .isPresent();
        if (isAway) giveUp(player);
    }
    // endregion

    /** The rounds are switched off: everybody gets the stake back. */
    void closeAll() {
        this.rooms.closeAll().forEach(room -> tell(room, "rounds.cancelled.off"));
        this.running.forEach(round -> round.cancel("rounds.cancelled.off"));
    }

    private void tell(Room<RoundSettings> room, String key, Object... values) {
        this.services.tell(room.members().stream().map(Member::id).toList(), key, values);
    }
}
