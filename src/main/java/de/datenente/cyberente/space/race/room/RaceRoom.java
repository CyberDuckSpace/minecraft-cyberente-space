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

import de.datenente.cyberente.space.race.track.StartGrid;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * A race that waits for its start, at one moment; it never changes, ask {@link RaceRooms} for the current one.
 *
 * @param members at least one, the first one leads
 * @param invited who may come even if it is not open; stays when they have come
 * @param banned who was thrown out and may not come back without an invitation
 */
public record RaceRoom(
        UUID id, RaceSettings settings, List<Member> members, Set<UUID> invited, Set<UUID> banned, Instant opened) {

    public record Member(UUID id, String name) {}

    public RaceRoom {
        members = List.copyOf(members);
        invited = Set.copyOf(invited);
        banned = Set.copyOf(banned);
    }

    static RaceRoom open(Member host, RaceSettings settings, Instant now) {
        return new RaceRoom(UUID.randomUUID(), settings, List.of(host), Set.of(), Set.of(), now);
    }

    public Member host() {
        return this.members.getFirst();
    }

    public boolean isHost(UUID player) {
        return host().id().equals(player);
    }

    public boolean contains(UUID player) {
        return member(player).isPresent();
    }

    public Optional<Member> member(UUID player) {
        return this.members.stream()
                .filter(member -> member.id().equals(player))
                .findFirst();
    }

    public boolean isFull() {
        return this.members.size() >= StartGrid.PLACES;
    }

    /** Whether they may come. */
    public boolean admits(UUID player) {
        return this.invited.contains(player) || this.settings.isOpen() && !this.banned.contains(player);
    }

    // region Changes
    RaceRoom with(Member member) {
        List<Member> more =
                Stream.concat(this.members.stream(), Stream.of(member)).toList();
        return new RaceRoom(this.id, this.settings, more, this.invited, this.banned, this.opened);
    }

    /** Only while others are left. */
    RaceRoom without(UUID player) {
        List<Member> rest = this.members.stream()
                .filter(member -> !member.id().equals(player))
                .toList();
        return new RaceRoom(this.id, this.settings, rest, this.invited, this.banned, this.opened);
    }

    RaceRoom inviting(UUID player) {
        return new RaceRoom(
                this.id,
                this.settings,
                this.members,
                with(this.invited, player),
                without(this.banned, player),
                this.opened);
    }

    RaceRoom banning(UUID player) {
        return new RaceRoom(
                this.id,
                this.settings,
                this.members,
                without(this.invited, player),
                with(this.banned, player),
                this.opened);
    }

    private static Set<UUID> with(Set<UUID> some, UUID other) {
        Set<UUID> more = new HashSet<>(some);
        more.add(other);
        return more;
    }

    private static Set<UUID> without(Set<UUID> some, UUID other) {
        Set<UUID> less = new HashSet<>(some);
        less.remove(other);
        return less;
    }
    // endregion
}
