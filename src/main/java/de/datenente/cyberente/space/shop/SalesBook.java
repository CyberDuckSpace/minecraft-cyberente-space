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
package de.datenente.cyberente.space.shop;

import java.time.LocalDate;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/** How much every player has earned with selling on each day, the same on all servers. From any thread. */
public interface SalesBook {

    /**
     * The answer to {@link #reserve}.
     *
     * @param isAccepted false if it would be more than the limit, or if it was taken back
     * @param earned on that day, with this sale if it is accepted
     */
    record Entry(boolean isAccepted, long earned) {}

    /** Whether the database was there at the last look. */
    boolean isAvailable();

    CompletableFuture<Long> earned(UUID player, LocalDate day);

    /**
     * Writes a sale down before it is paid. With the same key it counts once and the answer stays the same.
     *
     * @param limit for the whole day
     */
    CompletableFuture<Entry> reserve(UUID player, LocalDate day, long price, String key, long limit);

    /**
     * It could not be paid. Can be done again.
     *
     * @return what the player has earned on that day without it
     */
    CompletableFuture<Long> takeBack(String key);
}
