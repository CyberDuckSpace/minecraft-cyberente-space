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
package de.datenente.cyberente.space.cargo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.party.Party;
import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.freight.BoxPlace;
import de.datenente.cyberente.space.freight.BoxSize;
import de.datenente.cyberente.space.freight.BoxState;
import de.datenente.cyberente.space.freight.CargoBox;
import de.datenente.cyberente.space.freight.Crate;
import de.datenente.cyberente.space.freight.Order;
import de.datenente.cyberente.space.freight.OrderState;
import de.datenente.cyberente.space.vehicles.ship.Ship;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.UUID;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;

/** Who may do what with a box, which answer counts, and what the beam does. */
class CargoRulesTest {

    private static final UUID OWNER = new UUID(0, 1);
    private static final UUID FRIEND = new UUID(0, 2);
    private static final UUID STRANGER = new UUID(0, 3);
    private static final UUID BOX = new UUID(1, 1);
    private static final UUID SHIP = new UUID(2, 1);
    private static final Instant ARRIVAL = Instant.EPOCH.plusSeconds(60);

    private static CargoBox box(long version, @Nullable Order order) {
        return box(version, order, 1);
    }

    private static CargoBox box(long version, @Nullable Order order, int x) {
        return new CargoBox(
                BOX,
                OWNER,
                "Owner",
                BoxSize.SMALL,
                BoxState.STANDING,
                "a",
                new BoxPlace("minecraft:moon", x, 2, 3, 0),
                null,
                null,
                1,
                order,
                Instant.EPOCH,
                version);
    }

    private static Order order(OrderState state, Order.@Nullable Trip trip) {
        Crate crate = new Crate(BOX, OWNER, "Owner", "minecraft:moon", 1, 2, 3);
        return new Order(new UUID(3, 1), crate, "minecraft:mars", 50, 1, 6, ARRIVAL, state, trip);
    }

    // region Access
    private static BoxAccess access() {
        Party party = mock();
        when(party.contains(OWNER)).thenReturn(true);
        when(party.contains(FRIEND)).thenReturn(true);
        return new BoxAccess(player -> player.equals(STRANGER) ? Optional.empty() : Optional.of(party));
    }

    @Test
    void theOwnerAndTheirPartyMayDoEverything() {
        CargoBox box = box(1, null);
        for (UUID player : List.of(OWNER, FRIEND)) {
            assertTrue(access().mayOpen(player, box));
            assertTrue(access().mayMove(player, box));
        }
        assertFalse(access().mayOpen(STRANGER, box));
        assertFalse(access().mayMove(STRANGER, box));
    }

    @Test
    void aSealedBoxBelongsToItsCarrier() {
        CargoBox open = box(1, order(OrderState.OPEN, null));
        CargoBox accepted = box(1, order(OrderState.ACCEPTED, new Order.Trip(STRANGER, "Carrier", null)));
        for (UUID player : List.of(OWNER, FRIEND)) {
            assertFalse(access().mayOpen(player, open));
            assertFalse(access().mayMove(player, open));
            assertFalse(access().mayMove(player, accepted));
        }
        assertFalse(access().mayMove(STRANGER, open));
        assertTrue(access().mayMove(STRANGER, accepted));
        assertFalse(access().mayOpen(STRANGER, accepted), "carrying is not looking");
    }

    /** They held it somewhere else: it disappears there and stands at its place again, also if it stays sealed. */
    @Test
    void aBoxLeavesACarrierWhoHasLostTheOrder() {
        CargoBox carried = box(1, accepted(STRANGER), 9);
        assertTrue(BoxYard.isTakenBack(carried, box(2, order(OrderState.OPEN, null))));
        assertTrue(BoxYard.isTakenBack(carried, box(2, accepted(FRIEND))), "somebody else was quick");
        assertTrue(BoxYard.isTakenBack(carried, box(2, null)), "an admin has removed the order");
        assertFalse(BoxYard.isTakenBack(carried, box(2, accepted(STRANGER))), "they have only moved it");
        assertFalse(BoxYard.isTakenBack(carried, box(2, null, 9)), "it is there already");
        assertFalse(BoxYard.isTakenBack(box(1, order(OrderState.OPEN, null), 9), box(2, accepted(STRANGER))));
        assertFalse(BoxYard.isTakenBack(null, box(2, null)));
    }

    private static Order accepted(UUID carrier) {
        return order(OrderState.ACCEPTED, new Order.Trip(carrier, "Carrier", null));
    }
    // endregion

    // region Answers
    @Test
    void anOldAnswerBringsNoBoxBack() {
        BoxBook book = new BoxBook();
        long early = book.question();
        long late = book.question();
        assertTrue(book.isNews(box(2, null), late));
        assertFalse(book.isNews(box(1, null), early));
        assertFalse(book.isNews(box(1, null), book.question()), "the version decides first");
        assertFalse(book.isNews(box(2, null), early), "its order may have changed since then");
        assertTrue(book.isNews(box(2, null), book.question()));
    }

    /** Answers arrive in any order: in the end the newest one counts. */
    @Test
    void theNewestAnswerWins() {
        for (int seed = 0; seed < 500; seed++) {
            Random random = new Random(seed);
            BoxBook book = new BoxBook();
            record Answer(CargoBox box, long question) {}
            List<Answer> answers = new ArrayList<>();
            long version = 1;
            for (int step = 0; step < 20; step++) {
                if (random.nextBoolean()) version++;
                answers.add(new Answer(box(version, null), book.question()));
            }
            Collections.shuffle(answers, random);
            CargoBox shown = null;
            for (Answer answer : answers) if (book.isNews(answer.box(), answer.question())) shown = answer.box();
            assertEquals(version, shown.version(), "seed " + seed);
        }
    }

    @Test
    void aShipOnlyCountsWhatIsSure() {
        Ship ship = mock();
        when(ship.cargoId()).thenReturn(SHIP);
        CargoDeck deck = new CargoDeck(ship);
        assertEquals(-1, deck.count(), "nobody has asked yet");
        int first = deck.ask();
        int second = deck.ask();
        deck.answer(second, List.of(box(1, null)));
        deck.answer(first, List.of());
        assertEquals(1, deck.count(), "an old answer changes nothing");
        deck.startLoading();
        assertEquals(-1, deck.count());
        deck.endLoading();
        assertEquals(-1, deck.count());
        assertEquals(1, deck.boxes().size(), "whoever looks into it can go on");
        deck.answer(deck.ask(), List.of());
        assertEquals(0, deck.count());
    }

    /** The goods may have arrived by themselves on another server. */
    @Test
    void aShipAsksAgainWhenTheTimeOfAnOrderIsOver() {
        Ship ship = mock();
        when(ship.cargoId()).thenReturn(SHIP);
        CargoDeck deck = new CargoDeck(ship);
        deck.answer(deck.ask(), List.of(box(1, null), box(1, accepted(STRANGER))));
        assertFalse(deck.isOutdated(ARRIVAL));
        assertTrue(deck.isOutdated(ARRIVAL.plusSeconds(1)));
        deck.answer(deck.ask(), List.of(box(1, null)));
        assertFalse(deck.isOutdated(ARRIVAL.plusSeconds(1)));
    }
    // endregion

    // region Rest
    @Test
    void placesSurviveTheDatabase() {
        BoxPlace place = new BoxPlace("minecraft:moon", -12.123456789, 64.02, 7.5, 93.7f);
        assertEquals(place, BoxPlace.parse(place.save()));
        assertEquals(-13, place.blockX());
    }

    @Test
    void theBeamPullsUpAndNeverDown() {
        double gap = 32;
        for (int tick = 0; tick < 200; tick++) gap = BoxBeam.closer(gap, 1.7, 0.25);
        assertEquals(1.7, gap, 1e-9);
        assertEquals(1, BoxBeam.closer(1, 1.7, 0.25));
    }

    @Test
    void anItemKnowsItsSize() {
        PersistentDataContainer data = mock();
        when(data.get(SpaceKeys.of("cargo_box"), PersistentDataType.STRING)).thenReturn("LARGE");
        ItemStack item = mock();
        when(item.getPersistentDataContainer()).thenReturn(data);
        when(item.getType()).thenReturn(Material.PAPER);
        assertEquals(Optional.of(BoxSize.LARGE), BoxItem.size(item));
        when(item.getType()).thenReturn(Material.STONE);
        assertEquals(Optional.empty(), BoxItem.size(item));
        assertEquals("cargo_box_small", BoxItem.id(BoxSize.SMALL));
        assertEquals(BoxItem.id(BoxSize.LARGE), BoxYard.kind(BoxSize.LARGE).id());
    }
    // endregion
}
