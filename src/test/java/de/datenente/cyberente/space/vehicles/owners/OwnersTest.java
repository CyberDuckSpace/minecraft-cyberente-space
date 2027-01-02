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
package de.datenente.cyberente.space.vehicles.owners;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.party.Party;
import de.datenente.cyberente.party.PartyMember;
import de.datenente.cyberente.party.PartyRole;
import de.datenente.cyberente.party.PartySetting;
import de.datenente.cyberente.space.vehicles.Vehicle;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import org.bukkit.entity.Marker;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class OwnersTest {

    private static final long MINUTE = 60_000;

    private final Player owner = player(1);
    private final Player other = player(2);
    private final Vehicle vehicle = mock(Vehicle.class);
    private final PersistentDataContainer data = mock(PersistentDataContainer.class);
    private final Messages messages = mock(Messages.class);

    private final Owners.People people = new Owners.People() {
        @Override
        public OptionalLong leftAt(UUID player) {
            return OwnersTest.this.leftAt;
        }

        @Override
        public String name(UUID player) {
            return "Ada";
        }
    };

    private final Owners owners = new Owners(
            new OwnerRules(Duration.ofMinutes(30), Duration.ofMinutes(5), 0),
            this.people,
            player -> Optional.ofNullable(this.party),
            () -> this.now,
            this.messages);

    private long now = 1000 * MINUTE;
    private OptionalLong leftAt = OptionalLong.empty();
    private @Nullable Party party;
    private @Nullable UUID saved;
    private @Nullable Long usedAt;

    private static Player player(long id) {
        Player player = mock(Player.class);
        when(player.getUniqueId()).thenReturn(new UUID(0, id));
        return player;
    }

    @BeforeEach
    void theOwnerHasPlacedIt() {
        Marker root = mock(Marker.class);
        when(root.getPersistentDataContainer()).thenReturn(this.data);
        when(this.data.get(any(), eq(PersistentDataType.LONG))).thenAnswer(call -> this.usedAt);
        doAnswer(call -> this.usedAt = call.getArgument(2))
                .when(this.data)
                .set(any(), eq(PersistentDataType.LONG), anyLong());
        when(this.vehicle.root()).thenReturn(root);
        when(this.vehicle.owner()).thenAnswer(call -> this.saved);
        doAnswer(call -> this.saved = call.getArgument(0)).when(this.vehicle).setOwner(any());
        when(this.vehicle.riders()).thenReturn(List.of());
        this.owners.give(this.owner.getUniqueId(), this.vehicle);
    }

    @Test
    void onlyTheOwnerAndAdminsUseIt() {
        assertTrue(this.owners.mayUse(this.owner, this.vehicle));
        assertFalse(this.owners.mayUse(this.other, this.vehicle));
        when(this.other.hasPermission(Owners.ADMIN_PERMISSION)).thenReturn(true);
        assertTrue(this.owners.mayUse(this.other, this.vehicle));
        assertFalse(this.owners.claim(this.other, this.vehicle), "it still is not theirs");
        assertEquals(this.owner.getUniqueId(), this.saved);
    }

    /** One of a race: nobody gets it, with or without an owner. */
    @Test
    void nobodyHasALentOne() {
        when(this.data.has(any())).thenReturn(true);
        when(this.other.hasPermission(Owners.ADMIN_PERMISSION)).thenReturn(true);
        this.now += 60 * MINUTE;
        for (Player player : List.of(this.owner, this.other)) {
            assertFalse(this.owners.mayUse(player, this.vehicle));
            assertFalse(this.owners.mayRide(player, this.vehicle));
            assertFalse(this.owners.claim(player, this.vehicle));
        }
    }

    @Test
    void afterHalfAnHourItBelongsToTheNextDriver() {
        this.now += 29 * MINUTE;
        assertFalse(this.owners.mayUse(this.other, this.vehicle));
        this.now += MINUTE;
        assertTrue(this.owners.mayUse(this.other, this.vehicle));
        assertTrue(this.owners.claim(this.other, this.vehicle));
        assertFalse(this.owners.mayUse(this.owner, this.vehicle));
        assertEquals(this.now, this.usedAt);
    }

    @Test
    void itStaysTheirsWhileTheySitInIt() {
        when(this.vehicle.riders()).thenReturn(List.of(this.other, this.owner));
        this.now += 60 * MINUTE;
        assertFalse(this.owners.isFree(this.vehicle));
        this.owners.left(this.other, this.vehicle);
        assertEquals(this.now - 60 * MINUTE, this.usedAt);
        this.owners.left(this.owner, this.vehicle);
        assertEquals(this.now, this.usedAt);
    }

    @Test
    void whoeverLeavesTheServerLosesItSooner() {
        this.leftAt = OptionalLong.of(this.now);
        this.now += 4 * MINUTE;
        assertFalse(this.owners.isFree(this.vehicle));
        this.now += MINUTE;
        assertTrue(this.owners.isFree(this.vehicle));
    }

    @Test
    void vehiclesWithoutAnOwnerAreFree() {
        this.saved = null;
        assertTrue(this.owners.mayUse(this.other, this.vehicle));
        this.usedAt = null;
        this.owners.loaded(this.vehicle);
        assertNull(this.usedAt);
        assertTrue(this.owners.claim(this.other, this.vehicle));
    }

    /** Cars and ships that got an owner before the time was saved. */
    @Test
    void withoutATimeItStartsWhenTheVehicleLoads() {
        this.usedAt = null;
        this.owners.loaded(this.vehicle);
        assertEquals(this.now, this.usedAt);
        this.now += MINUTE;
        this.owners.loaded(this.vehicle);
        assertEquals(this.now - MINUTE, this.usedAt);
    }

    private Party party(PartySetting... settings) {
        List<PartyMember> members = Stream.of(this.owner, this.other)
                .map(player -> new PartyMember(
                        player.getUniqueId(), "Ada", player == this.owner ? PartyRole.LEADER : PartyRole.MEMBER, true))
                .toList();
        return new Party(new UUID(9, 9), members, Set.of(settings));
    }

    @Test
    void withTheSettingThePartyOnlyRides() {
        this.party = party(PartySetting.PASSENGERS);
        assertTrue(this.owners.mayUse(this.owner, this.vehicle));
        assertFalse(this.owners.mayUse(this.other, this.vehicle));
        assertFalse(this.owners.mayRide(this.other, this.vehicle), "nobody drives it");
        this.owners.refuse(this.other, this.vehicle);
        verify(this.messages).send(this.other, "vehicle.owner.passenger");
        when(this.vehicle.riders()).thenReturn(List.of(this.owner));
        assertTrue(this.owners.mayRide(this.other, this.vehicle));
        assertFalse(this.owners.mayUse(this.other, this.vehicle));
        when(this.vehicle.riders()).thenReturn(List.of());
        this.now += 30 * MINUTE;
        assertTrue(this.owners.mayUse(this.other, this.vehicle), "it is free for everybody");
    }

    @Test
    void thePartyMayDoAllTheOwnerMay() {
        assertFalse(this.owners.mayRide(this.other, this.vehicle));
        assertFalse(this.owners.mayUse(this.other, this.vehicle));
        when(this.vehicle.riders()).thenReturn(List.of(this.owner));
        assertTrue(this.owners.mayRide(this.other, this.vehicle), "the owner is a passenger");
        when(this.vehicle.riders()).thenReturn(List.of());
        this.party = party();
        assertTrue(this.owners.mayRide(this.other, this.vehicle));
        assertTrue(this.owners.mayUse(this.other, this.vehicle));
        this.owners.claim(this.other, this.vehicle);
        assertEquals(this.owner.getUniqueId(), this.saved, "the party uses it, but it stays theirs");
    }

    @Test
    void strangersReadWhoseItIsAndForHowLong() {
        this.now += MINUTE / 2;
        this.owners.refuse(this.other, this.vehicle);
        verify(this.messages).send(this.other, "vehicle.owner.taken", "Ada", 30L);
        when(this.vehicle.riders()).thenReturn(List.of(this.owner));
        this.owners.refuse(this.other, this.vehicle);
        verify(this.messages).send(this.other, "vehicle.owner.aboard", "Ada");
    }

    @Test
    void theTimeIsSavedOnTheWay() {
        when(this.vehicle.riders()).thenReturn(List.of(this.owner));
        when(this.vehicle.ticks()).thenReturn(Owners.SAVE_INTERVAL_TICKS - 1, Owners.SAVE_INTERVAL_TICKS);
        this.now += MINUTE;
        this.owners.tick(this.vehicle);
        assertEquals(this.now - MINUTE, this.usedAt);
        this.owners.tick(this.vehicle);
        assertEquals(this.now, this.usedAt);
    }
}
