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
package de.datenente.cyberente.space.race.room;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.messages.TextClicks;
import de.datenente.cyberente.modes.PlayModeChangeEvent;
import de.datenente.cyberente.party.Party;
import de.datenente.cyberente.party.PartyMember;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.modes.SpaceMode;
import de.datenente.cyberente.space.payments.Cashier;
import de.datenente.cyberente.space.race.run.Races;
import de.datenente.cyberente.space.rooms.Room;
import de.datenente.cyberente.space.rooms.Room.Member;
import de.datenente.cyberente.space.rooms.Rooms;
import de.datenente.cyberente.space.rooms.Rooms.Joining;
import de.datenente.cyberente.space.rooms.StakeSettings;
import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

/**
 * What players do before a race: open one, come along, invite, throw out and start. Tells everybody it concerns.
 *
 * @param <S> what whoever opens a race can choose
 */
public final class WaitingRoom<S extends StakeSettings<S>> implements Listener {

    /** Nobody waits longer for a host who does not start. */
    private static final Duration MAX_WAIT = Duration.ofMinutes(10);

    private static final Duration PERIOD = Duration.ofSeconds(30);

    private final TaskScheduler scheduler;
    private final Messages messages;
    private final Rooms<S> rooms = new Rooms<>();
    private final Races<S> races;
    private final Function<UUID, Optional<Party>> partyOf;
    private final Cashier cashier;
    private final SpaceMode mode;
    private final Clock clock;
    private final String command;

    /** @param command in front of {@code join} and {@code leave} */
    public WaitingRoom(
            TaskScheduler scheduler,
            Messages messages,
            Races<S> races,
            Function<UUID, Optional<Party>> partyOf,
            Cashier cashier,
            SpaceMode mode,
            Clock clock,
            String command) {
        this.scheduler = scheduler;
        this.messages = messages;
        this.races = races;
        this.partyOf = partyOf;
        this.cashier = cashier;
        this.mode = mode;
        this.clock = clock;
        this.command = command;
    }

    public void start() {
        this.scheduler.runAsyncTimer(
                timer -> this.rooms.expire(this.clock.instant(), MAX_WAIT).forEach(room -> tell(room, "race.room.old")),
                PERIOD,
                PERIOD);
    }

    /** For the menu. */
    public Rooms<S> rooms() {
        return this.rooms;
    }

    private static Member member(Player player) {
        return new Member(player.getUniqueId(), player.getName());
    }

    /** Whether somebody cannot race: in a minigame, or they drive already; they get to know it. */
    private boolean isBusy(Player player) {
        if (!this.mode.hasTrade(player)) {
            this.messages.send(player, this.mode.noTradeKey(player));
            return true;
        }
        if (!this.races.isRacing(player.getUniqueId())) return false;
        this.messages.send(player, "race.busy", leaveCommand());
        return true;
    }

    private String leaveCommand() {
        return this.command + " leave";
    }

    // region Open
    /** On the player's thread, like everything players ask for. The party of a leader comes along. */
    public void open(Player host, S wanted) {
        if (isBusy(host)) return;
        S settings = this.cashier.money().isPresent() ? wanted : wanted.withoutStake();
        if (this.rooms.open(member(host), settings, this.clock.instant()).isEmpty()) {
            this.messages.send(host, "race.room.waiting-already", leaveCommand());
            return;
        }
        this.partyOf
                .apply(host.getUniqueId())
                .filter(party -> party.isLeader(host.getUniqueId()))
                .ifPresent(party -> this.scheduler.runGlobal(() -> bringParty(host, party, settings.stake() == 0)));
    }

    /** Nobody pays without being asked: with a stake they only get an invitation. */
    private void bringParty(Player host, Party party, boolean isFree) {
        for (PartyMember other : party.members()) {
            Player player = Bukkit.getPlayer(other.id());
            if (player == null || player.equals(host) || !this.mode.hasTrade(player) || this.races.isRacing(other.id()))
                continue;
            Optional<Room<S>> room = this.rooms.invite(host.getUniqueId(), other.id());
            if (room.isEmpty()) continue;
            if (isFree && this.rooms.join(room.get().id(), member(player)) == Joining.JOINED) {
                this.messages.send(player, "race.room.came-along", host.getName(), leaveCommand());
            } else {
                sendInvitation(player, room.get());
            }
        }
    }

    /** Against the clock, at once. */
    public void driveAlone(Player player, S settings) {
        if (isBusy(player)) return;
        leaveSilently(player);
        if (!this.races.start(List.of(member(player)), settings.withoutStake())) {
            this.messages.send(player, "race.full");
        }
    }
    // endregion

    // region Come and go
    /** @return whether they wait there now */
    public boolean join(Player player, UUID id) {
        if (isBusy(player)) return false;
        Joining joining = this.rooms.join(id, member(player));
        switch (joining) {
            case JOINED ->
                this.rooms
                        .find(id)
                        .ifPresent(room -> tell(
                                room,
                                "race.room.joined",
                                player.getName(),
                                room.members().size()));
            case GONE -> this.messages.send(player, "race.room.gone");
            case FULL -> this.messages.send(player, "race.room.full");
            case NOT_INVITED -> this.messages.send(player, "race.room.not-invited");
            case ELSEWHERE -> this.messages.send(player, "race.room.waiting-already", leaveCommand());
        }
        return joining == Joining.JOINED;
    }

    /** @return false if they do not wait */
    public boolean leave(Player player) {
        boolean waited = leaveSilently(player);
        if (waited) this.messages.send(player, "race.room.left");
        return waited;
    }

    private boolean leaveSilently(Player player) {
        Optional<Rooms.Leaving<S>> leaving = this.rooms.leave(player.getUniqueId());
        leaving.ifPresent(left -> {
            Room<S> rest = left.after();
            if (rest == null) return;
            if (left.hasNewHost())
                tell(rest, "race.room.new-host", player.getName(), rest.host().name());
            else tell(rest, "race.room.someone-left", player.getName());
        });
        return leaving.isPresent();
    }

    /** Somebody else may start the race, and nobody pays a stake from within a minigame. */
    @EventHandler
    public void onChangedMode(PlayModeChangeEvent event) {
        if (!this.mode.hasTrade(event.getPlayer())) leave(event.getPlayer());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        leaveSilently(event.getPlayer());
    }
    // endregion

    // region Host
    public void invite(Player host, Player guest) {
        Optional<Room<S>> room = this.rooms.invite(host.getUniqueId(), guest.getUniqueId());
        if (room.isEmpty()) {
            this.messages.send(host, "race.room.gone");
            return;
        }
        sendInvitation(guest, room.get());
        this.messages.send(host, "race.room.invited", guest.getName());
    }

    /** Bedrock players cannot click it, so it names the command as well. */
    private void sendInvitation(Player guest, Room<S> room) {
        String host = room.host().name();
        String join = this.command + " join " + host;
        long stake = room.settings().stake();
        Component text = this.cashier
                .money()
                .filter(money -> stake > 0)
                .map(money -> this.messages.text("race.room.invited-stake", host, join, money.text(stake)))
                .orElseGet(() -> this.messages.text("race.room.invited-free", host, join));
        guest.sendMessage(this.messages.shownTo(guest, TextClicks.whole(text, ClickEvent.runCommand(join))));
    }

    public void kick(Player host, Member guest) {
        if (this.rooms.kick(host.getUniqueId(), guest.id()).isEmpty()) return;
        tell(guest.id(), "race.room.kicked");
        this.messages.send(host, "race.room.kicked-other", guest.name());
    }

    /** Everybody who waits drives. */
    public void start(Player host) {
        Room<S> waiting = this.rooms
                .of(host.getUniqueId())
                .filter(room -> room.isHost(host.getUniqueId()))
                .orElse(null);
        if (waiting == null) {
            this.messages.send(host, "race.room.gone");
            return;
        }
        if (waiting.members().size() < 2) {
            this.messages.send(host, "race.room.alone");
            return;
        }
        Optional<Room<S>> started = this.rooms.start(host.getUniqueId());
        started.ifPresent(room -> {
            if (this.races.start(room.members(), room.settings())) return;
            tell(room, "race.full");
        });
    }
    // endregion

    /** The races are switched off. */
    public void closeAll() {
        this.rooms.closeAll().forEach(room -> tell(room, "race.cancelled.off"));
    }

    private void tell(Room<S> room, String key, Object... values) {
        room.members().forEach(member -> tell(member.id(), key, values));
    }

    private void tell(UUID id, String key, Object... values) {
        this.scheduler.runGlobal(() -> {
            Player player = Bukkit.getPlayer(id);
            if (player != null) this.messages.send(player, key, values);
        });
    }
}
