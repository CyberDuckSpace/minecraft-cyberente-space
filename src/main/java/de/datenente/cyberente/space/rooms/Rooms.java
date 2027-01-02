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
package de.datenente.cyberente.space.rooms;

import de.datenente.cyberente.space.rooms.Room.Member;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;
import org.jspecify.annotations.Nullable;

/** All games of one kind on this server that wait for their start. Everybody is in one at most. From any thread. */
public final class Rooms<S extends RoomSettings> {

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
    public record Leaving<S extends RoomSettings>(
            Room<S> before, @Nullable Room<S> after) {

        /** Whether somebody else leads now. */
        public boolean hasNewHost() {
            return this.after != null && !this.after.host().equals(this.before.host());
        }
    }

    private final Map<UUID, Room<S>> rooms = new HashMap<>();

    // region Look
    /** The one somebody waits in. */
    public synchronized Optional<Room<S>> of(UUID player) {
        return this.rooms.values().stream()
                .filter(room -> room.contains(player))
                .findFirst();
    }

    public synchronized Optional<Room<S>> find(UUID room) {
        return Optional.ofNullable(this.rooms.get(room));
    }

    /** Oldest first. */
    public synchronized List<Room<S>> all() {
        return this.rooms.values().stream()
                .sorted(Comparator.comparing(Room::opened))
                .toList();
    }

    /** Those somebody may join, oldest first. */
    public synchronized List<Room<S>> openFor(UUID player) {
        return all().stream()
                .filter(room -> room.admits(player) && !room.isFull())
                .toList();
    }
    // endregion

    // region Members
    /** @return empty if they wait in another one */
    public synchronized Optional<Room<S>> open(Member host, S settings, Instant now) {
        if (of(host.id()).isPresent()) return Optional.empty();
        Room<S> room = Room.open(host, settings, now);
        this.rooms.put(room.id(), room);
        return Optional.of(room);
    }

    public synchronized Joining join(UUID room, Member member) {
        Room<S> wanted = this.rooms.get(room);
        if (wanted == null) return Joining.GONE;
        if (of(member.id()).isPresent()) return Joining.ELSEWHERE;
        if (!wanted.admits(member.id())) return Joining.NOT_INVITED;
        if (wanted.isFull()) return Joining.FULL;
        this.rooms.put(room, wanted.with(member));
        return Joining.JOINED;
    }

    /** Whoever came next leads if it was the host. Empty if they do not wait. */
    public synchronized Optional<Leaving<S>> leave(UUID player) {
        return of(player).map(room -> {
            if (room.members().size() == 1) {
                this.rooms.remove(room.id());
                return new Leaving<>(room, null);
            }
            Room<S> rest = room.without(player);
            this.rooms.put(room.id(), rest);
            return new Leaving<>(room, rest);
        });
    }

    /** @return the room, empty if somebody else leads it */
    public synchronized Optional<Room<S>> invite(UUID host, UUID player) {
        return ledBy(host).filter(room -> !room.contains(player)).map(room -> put(room.inviting(player)));
    }

    /** @return the room without them, empty if somebody else leads it or they are not there */
    public synchronized Optional<Room<S>> kick(UUID host, UUID player) {
        if (host.equals(player)) return Optional.empty();
        return ledBy(host)
                .filter(room -> room.contains(player))
                .map(room -> put(room.without(player).banning(player)));
    }

    private Optional<Room<S>> ledBy(UUID host) {
        return of(host).filter(room -> room.isHost(host));
    }

    private Room<S> put(Room<S> room) {
        this.rooms.put(room.id(), room);
        return room;
    }
    // endregion

    // region End
    /** The game begins: nobody waits any more. Empty if somebody else leads it or it has started already. */
    public synchronized Optional<Room<S>> start(UUID host) {
        Optional<Room<S>> room = ledBy(host);
        room.ifPresent(started -> this.rooms.remove(started.id()));
        return room;
    }

    /** Closes those that wait for too long. */
    public synchronized List<Room<S>> expire(Instant now, Duration limit) {
        return closeIf(room -> room.opened().plus(limit).isBefore(now));
    }

    public synchronized List<Room<S>> closeAll() {
        return closeIf(room -> true);
    }

    public synchronized List<Room<S>> closeIf(Predicate<Room<S>> isOver) {
        List<Room<S>> closed = this.rooms.values().stream().filter(isOver).toList();
        closed.forEach(room -> this.rooms.remove(room.id()));
        return closed;
    }
    // endregion
}
