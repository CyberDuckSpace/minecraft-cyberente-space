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
package de.datenente.cyberente.space.race.money;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/** Where the stakes are written down. Every step is one transaction and can be repeated. */
interface StakeBook {

    /** @param isPaying whether it is not known yet if the money is taken */
    record Open(Stake stake, boolean isPaying) {}

    /** Notes that it is about to be paid. */
    CompletableFuture<Boolean> reserve(Stake stake);

    /** Whether it is still not known if it is paid. */
    CompletableFuture<Boolean> isPaying(Stake stake);

    CompletableFuture<Void> paid(Stake stake);

    CompletableFuture<Void> refused(Stake stake);

    /** The player gets it back, if it is paid and still in the pot. */
    CompletableFuture<Void> giveBack(Stake stake);

    /**
     * The pot goes to the first ones, if the stakes are still in it.
     *
     * @return what everybody gets, also if it was done before
     */
    CompletableFuture<Map<UUID, Long>> settle(Settlement settlement);

    /** Those of this server that are neither returned nor spent. */
    CompletableFuture<List<Open>> open();
}
