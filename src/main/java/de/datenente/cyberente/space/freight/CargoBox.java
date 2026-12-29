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
 * A cargo box as the database has it.
 *
 * @param server where it stands, or stood when it was loaded
 * @param ship in whose hold it is, only if it is {@link BoxState#ABOARD}
 * @param target the station where its owner wants the content
 * @param stacks how many slots are used
 * @param order one that is not over: then the box is sealed
 * @param moved when it last was loaded, unloaded or moved
 */
public record CargoBox(
        UUID id,
        UUID owner,
        String ownerName,
        BoxSize size,
        BoxState state,
        String server,
        BoxPlace place,
        @Nullable UUID ship,
        @Nullable String target,
        int stacks,
        @Nullable Order order,
        Instant moved,
        long version) {

    public boolean isStanding() {
        return this.state == BoxState.STANDING;
    }

    public boolean isAboard(UUID wanted) {
        return this.state == BoxState.ABOARD && wanted.equals(this.ship);
    }

    public boolean isSealed() {
        return this.order != null;
    }

    public boolean isCarriedBy(UUID player) {
        return this.order != null && this.order.isCarriedBy(player);
    }
}
