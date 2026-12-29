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

import de.datenente.cyberente.space.race.room.RaceRoom.Member;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** All races of this server that wait for their start. Everybody is in one at most. From any thread. */
public final class RaceRooms {

    /** What came of joining. */
    public enum Joining {
        JOINED,
        /** It has started, or nobody is left. */
        GONE,
        FULL,
        NOT_INVITED,
        /** They wait in another one, or in this one already. */
        ELSEWHERE
    }

    /**
     * Somebody has left.
     *
     * @param before with them
     * @param after null if nobody is left
     */
    public record Leaving(RaceRoom before, @Nullable RaceRoom after) {

        /** Whether somebody else leads now. */
        public boolean hasNewHost() {
            return this.after != null && !this.after.host().equals(this.before.host());
        }
    }

    private final Map<UUID, RaceRoom> rooms = new HashMap<>();

    // region Look
    /** The one somebody waits in. */
    public synchronized Optional<RaceRoom> of(UUID player) {
        return this.rooms.values().stream()
                .filter(room -> room.contains(player))
                .findFirst();
    }

    public synchronized Optional<RaceRoom> find(UUID room) {
        return Optional.ofNullable(this.rooms.get(room));
    }

    /** Those somebody may join, oldest first. */
    public synchronized List<RaceRoom> openFor(UUID player) {
        return this.rooms.values().stream()
                .filter(room -> room.admits(player) && !room.isFull())
                .sorted(Comparator.comparing(RaceRoom::opened))
                .toList();
    }
    // endregion

    // region Members
    /** @return empty if they wait in another one */
    public synchronized Optional<RaceRoom> open(Member host, RaceSettings settings, Instant now) {
        if (of(host.id()).isPresent()) return Optional.empty();
        RaceRoom room = RaceRoom.open(host, settings, now);
        this.rooms.put(room.id(), room);
        return Optional.of(room);
    }

    public synchronized Joining join(UUID room, Member member) {
        RaceRoom wanted = this.rooms.get(room);
        if (wanted == null) return Joining.GONE;
        if (of(member.id()).isPresent()) return Joining.ELSEWHERE;
        if (!wanted.admits(member.id())) return Joining.NOT_INVITED;
        if (wanted.isFull()) return Joining.FULL;
        this.rooms.put(room, wanted.with(member));
        return Joining.JOINED;
    }

    /** Whoever came next leads if it was the host. Empty if they do not wait. */
    public synchronized Optional<Leaving> leave(UUID player) {
        return of(player).map(room -> {
            if (room.members().size() == 1) {
                this.rooms.remove(room.id());
                return new Leaving(room, null);
            }
            RaceRoom rest = room.without(player);
            this.rooms.put(room.id(), rest);
            return new Leaving(room, rest);
        });
    }

    /** @return the room, empty if somebody else leads it */
    public synchronized Optional<RaceRoom> invite(UUID host, UUID player) {
        return ledBy(host).filter(room -> !room.contains(player)).map(room -> put(room.inviting(player)));
    }

    /** @return the room without them, empty if somebody else leads it or they are not there */
    public synchronized Optional<RaceRoom> kick(UUID host, UUID player) {
        if (host.equals(player)) return Optional.empty();
        return ledBy(host)
                .filter(room -> room.contains(player))
                .map(room -> put(room.without(player).banning(player)));
    }

    private Optional<RaceRoom> ledBy(UUID host) {
        return of(host).filter(room -> room.isHost(host));
    }

    private RaceRoom put(RaceRoom room) {
        this.rooms.put(room.id(), room);
        return room;
    }
    // endregion

    // region End
    /** The race begins: nobody waits any more. Empty if somebody else leads it or it has started already. */
    public synchronized Optional<RaceRoom> start(UUID host) {
        Optional<RaceRoom> room = ledBy(host);
        room.ifPresent(started -> this.rooms.remove(started.id()));
        return room;
    }

    /** Closes those that wait for too long. */
    public synchronized List<RaceRoom> expire(Instant now, Duration limit) {
        List<RaceRoom> old = this.rooms.values().stream()
                .filter(room -> room.opened().plus(limit).isBefore(now))
                .toList();
        old.forEach(room -> this.rooms.remove(room.id()));
        return old;
    }

    public synchronized List<RaceRoom> closeAll() {
        List<RaceRoom> all = List.copyOf(this.rooms.values());
        this.rooms.clear();
        return all;
    }
    // endregion
}
