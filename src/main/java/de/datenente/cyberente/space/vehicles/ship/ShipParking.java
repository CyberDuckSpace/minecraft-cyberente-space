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
package de.datenente.cyberente.space.vehicles.ship;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.vehicles.ship.LandingQueue.Berth;
import de.datenente.cyberente.space.vehicles.ship.ParkingOffer.Place;
import de.datenente.cyberente.space.vehicles.ship.ParkingPlaces.Choice;
import de.datenente.cyberente.space.vehicles.ship.flight.ShipFlight;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/**
 * Offers the pilot of a {@link Ship} who flies by hand a free place to land, and lands there when they confirm it: on a landing pad
 * nearby, or else on the ground below. It only looks now and then, and {@link ShipAutopilot} does the flying. On the region of the
 * ship.
 */
final class ShipParking {

    static final int LOOK_INTERVAL_TICKS = 20;

    /** Lower than this the ship is as good as landed. */
    private static final double LOW_GAP = 2;

    /** Whoever has just taken off does not want to land. */
    static final int TAKE_OFF_TICKS = 60;

    /** After this time no answer comes any more, for example because the world is gone. */
    private static final int LOST_TICKS = 100;

    private static final int NEVER = -LOST_TICKS;

    private final Ship ship;
    private final ShipFlight flight;
    private final ShipGround ground;
    private final ParkingOffer offer = new ParkingOffer();

    /** When the ship was low for the last time. */
    private int lowAt;

    private int searchedAt = NEVER;
    private int confirmedAt = NEVER;

    /** Counts the searches: the answer to an old one means nothing. */
    private int search;

    ShipParking(Ship ship, ShipFlight flight, ShipGround ground) {
        this.ship = ship;
        this.flight = flight;
        this.ground = ground;
    }

    boolean isOffered() {
        return this.offer.isOpen();
    }

    // region Offer
    /** Every tick while somebody flies by hand. */
    void tick() {
        int now = this.ship.ticks();
        if (now % LOOK_INTERVAL_TICKS != 0 || now - this.confirmedAt < LOST_TICKS) return;
        double gap = this.ground.gap();
        if (gap <= LOW_GAP) {
            this.lowAt = now;
            close();
        } else if (now - this.lowAt >= TAKE_OFF_TICKS && now - this.searchedAt >= LOST_TICKS) {
            look(now, gap);
        }
    }

    private void look(int now, double gap) {
        List<Choice> choices = choices(gap, this.offer.allowsGround(this.flight.speed(), gap));
        if (choices.isEmpty()) {
            this.offer.found(Place.NONE);
            return;
        }
        this.searchedAt = now;
        int mine = ++this.search;
        search().look(choices, place -> this.ship.fleet().runOn(this.ship.seat(), () -> found(mine, place), () -> {}));
    }

    private void found(int mine, Place place) {
        if (mine != this.search) return;
        this.searchedAt = NEVER;
        this.offer.found(place);
    }

    /** Nobody flies by hand: there is nothing to offer, whatever is found now. */
    void close() {
        this.offer.close();
        this.search++;
        this.searchedAt = NEVER;
    }

    private List<Choice> choices(double gap, boolean withGround) {
        ParkingPlaces places = this.ship.services().places();
        Location place = this.ship.place();
        List<Choice> choices = new ArrayList<>(places.pads(place, this.offer.padRange()));
        if (withGround && !this.ground.isOverVoid()) {
            choices.addAll(places.ground(
                    place.clone().subtract(0, gap, 0), this.ship.model().ground()));
        }
        return choices;
    }

    private ParkingSearch search() {
        return new ParkingSearch(
                this.ship.fleet().landing(),
                this.ship.root().getUniqueId(),
                this.ship.model().ground());
    }
    // endregion

    // region Confirmation
    /** The pilot wants to land. The place is chosen anew, as somebody else can have taken it since the last look. */
    void confirm(Player pilot) {
        if (!this.offer.isOpen()) return;
        double gap = this.ground.gap();
        List<Choice> choices = choices(gap, gap <= ParkingOffer.GROUND_HIGH);
        close();
        int asked = this.ship.ticks();
        this.confirmedAt = asked;
        search().reserve(
                        choices,
                        berth -> this.ship.fleet().runOn(this.ship.seat(), () -> confirmed(pilot, asked, berth), () -> {
                            if (berth != null) berth.release();
                        }));
    }

    /** @param berth null if nothing is free any more */
    private void confirmed(Player pilot, int asked, @Nullable Berth berth) {
        boolean isWaiting = this.confirmedAt == asked && this.ship.ticks() - asked < LOST_TICKS;
        boolean isFlying = !this.ship.isRemoved()
                && pilot.equals(this.ship.driver())
                && this.ship.autopilot().isManual();
        if (isWaiting) this.confirmedAt = NEVER;
        if (berth != null && isWaiting && isFlying) this.ship.park(pilot, berth);
        else if (berth != null) berth.release();
        else if (isFlying) this.ship.services().messages().send(pilot, "ship.parking.none");
    }
    // endregion

    /** What the pilot can do, for the line with speed and height. */
    Optional<Component> hint(Player pilot) {
        Messages messages = this.ship.services().messages();
        return switch (this.offer.place()) {
            case NONE -> Optional.empty();
            case PAD -> Optional.of(messages.text("ship.parking.hint-pad", key(pilot, messages)));
            case GROUND -> Optional.of(messages.text("ship.parking.hint-ground", key(pilot, messages)));
        };
    }

    private Component key(Player pilot, Messages messages) {
        if (!this.ship.tools().hasOfferSlot()) return messages.text("ship.parking.key-menu");
        boolean bedrock = this.ship.services().viewers().isBedrock(pilot);
        return messages.text(bedrock ? "ship.parking.key-bedrock" : "ship.parking.key-java");
    }
}
