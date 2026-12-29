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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.datenente.cyberente.space.race.room.RaceRoom.Member;
import de.datenente.cyberente.space.race.room.RaceRooms.Joining;
import de.datenente.cyberente.space.race.room.RaceRooms.Leaving;
import de.datenente.cyberente.space.race.track.StartGrid;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class RaceRoomsTest {

    private static final Instant NOW = Instant.EPOCH;
    private static final Member HOST = member(1);
    private static final Member ALEX = member(2);
    private static final Member STEVE = member(3);

    private final RaceRooms rooms = new RaceRooms();

    private static Member member(long id) {
        return new Member(new UUID(0, id), "Player" + id);
    }

    private UUID open(boolean isOpen) {
        return this.rooms
                .open(HOST, RaceSettings.USUAL.withOpen(isOpen), NOW)
                .orElseThrow()
                .id();
    }

    @Test
    void nobodyWaitsInTwoRaces() {
        UUID room = open(true);
        assertEquals(Joining.JOINED, this.rooms.join(room, ALEX));
        assertEquals(Joining.ELSEWHERE, this.rooms.join(room, ALEX));
        assertEquals(Optional.empty(), this.rooms.open(ALEX, RaceSettings.USUAL, NOW));
        UUID other =
                this.rooms.open(STEVE, RaceSettings.USUAL, NOW).orElseThrow().id();
        assertEquals(Joining.ELSEWHERE, this.rooms.join(other, ALEX));
    }

    @Test
    void onlyInvitedPlayersComeIntoAClosedOne() {
        UUID room = open(false);
        assertEquals(List.of(), this.rooms.openFor(ALEX.id()));
        assertEquals(Joining.NOT_INVITED, this.rooms.join(room, ALEX));
        assertEquals(Optional.empty(), this.rooms.invite(ALEX.id(), ALEX.id()), "only the host invites");
        assertTrue(this.rooms.invite(HOST.id(), ALEX.id()).isPresent());
        assertEquals(1, this.rooms.openFor(ALEX.id()).size());
        assertEquals(Joining.JOINED, this.rooms.join(room, ALEX));
    }

    @Test
    void whoWasThrownOutNeedsAnInvitation() {
        UUID room = open(true);
        this.rooms.join(room, ALEX);
        assertEquals(Optional.empty(), this.rooms.kick(ALEX.id(), HOST.id()));
        assertEquals(Optional.empty(), this.rooms.kick(HOST.id(), HOST.id()));
        assertTrue(this.rooms.kick(HOST.id(), ALEX.id()).isPresent());
        assertEquals(Joining.NOT_INVITED, this.rooms.join(room, ALEX));
        this.rooms.invite(HOST.id(), ALEX.id());
        assertEquals(Joining.JOINED, this.rooms.join(room, ALEX));
    }

    @Test
    void thereIsRoomForEight() {
        UUID room = open(true);
        for (int id = 2; id <= StartGrid.PLACES; id++) assertEquals(Joining.JOINED, this.rooms.join(room, member(id)));
        assertEquals(Joining.FULL, this.rooms.join(room, member(99)));
        assertEquals(List.of(), this.rooms.openFor(new UUID(0, 99)));
    }

    @Test
    void theNextOneLeadsWhenTheHostLeaves() {
        UUID room = open(true);
        this.rooms.join(room, ALEX);
        this.rooms.join(room, STEVE);
        Leaving leaving = this.rooms.leave(HOST.id()).orElseThrow();
        assertTrue(leaving.hasNewHost());
        assertEquals(ALEX, leaving.after().host());
        assertFalse(this.rooms.leave(STEVE.id()).orElseThrow().hasNewHost());
        assertNull(this.rooms.leave(ALEX.id()).orElseThrow().after());
        assertEquals(Optional.empty(), this.rooms.find(room));
        assertEquals(Optional.empty(), this.rooms.leave(ALEX.id()));
    }

    @Test
    void itStartsOnceAndOnlyByItsHost() {
        UUID room = open(true);
        this.rooms.join(room, ALEX);
        assertEquals(Optional.empty(), this.rooms.start(ALEX.id()));
        assertEquals(2, this.rooms.start(HOST.id()).orElseThrow().members().size());
        assertEquals(Optional.empty(), this.rooms.start(HOST.id()));
        assertEquals(Joining.GONE, this.rooms.join(room, STEVE));
    }

    @Test
    void whatNobodyStartsIsClosed() {
        open(true);
        Duration limit = Duration.ofMinutes(10);
        assertEquals(List.of(), this.rooms.expire(NOW.plus(limit), limit));
        assertEquals(1, this.rooms.expire(NOW.plus(limit).plusSeconds(1), limit).size());
        assertEquals(Optional.empty(), this.rooms.of(HOST.id()));
    }

    @Test
    void theSettingsGoAround() {
        RaceSettings settings = RaceSettings.USUAL;
        for (int click = 0; click < RaceSettings.STAKES.size(); click++) settings = settings.withNextStake();
        for (int click = 0; click < RaceSettings.MAX_LAPS; click++) settings = settings.withNextLaps();
        assertEquals(RaceSettings.USUAL, settings);
    }
}
