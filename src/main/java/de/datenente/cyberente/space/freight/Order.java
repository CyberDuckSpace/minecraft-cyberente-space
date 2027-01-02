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
package de.datenente.cyberente.space.freight;

import java.time.Instant;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * A pickup order as players see it.
 *
 * @param base the station where the goods go
 * @param stacks how many slots of the crate are used
 * @param hours after which the goods arrive by themselves; {@code null} for an order from before customers chose it
 * @param arrival when they do; {@code null} before the wage is paid
 * @param trip {@code null} as long as nobody has accepted it
 */
public record Order(
        UUID id,
        Crate crate,
        String base,
        long wage,
        int stacks,
        @Nullable Integer hours,
        @Nullable Instant arrival,
        OrderState state,
        @Nullable Trip trip) {

    /** @param ship the freighter with the goods; {@code null} before they are loaded */
    public record Trip(
            UUID carrier, String carrierName, @Nullable UUID ship) {}

    static Order of(SQLOrder row, Crate crate) {
        return new Order(
                UUID.fromString(row.getId()),
                crate,
                row.getBase(),
                row.getWage(),
                row.getStacks(),
                row.getHours(),
                row.getDeadline(),
                row.getState(),
                trip(row));
    }

    private static @Nullable Trip trip(SQLOrder row) {
        if (row.getState() != OrderState.ACCEPTED) return null;
        return new Trip(
                UUID.fromString(row.getCarrier()),
                row.getCarrierName(),
                row.getShip() == null ? null : UUID.fromString(row.getShip()));
    }

    boolean isCarriedBy(UUID player) {
        return this.trip != null && this.trip.carrier().equals(player);
    }

    boolean isOpen() {
        return this.state == OrderState.OPEN;
    }
}
