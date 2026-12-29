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
package de.datenente.cyberente.space.stationchest;

import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.payments.Cashier;
import de.datenente.cyberente.space.payments.Cashier.Outcome;
import de.datenente.cyberente.space.payments.Cashier.Receipt;
import de.datenente.cyberente.space.payments.Cashier.Reservation;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;

/**
 * Takes what players pay for the chest of a station. What a crash or a lost database has interrupted is finished later, also
 * while the chest is switched off.
 */
public final class ChestPayments {

    private static final Duration PERIOD = Duration.ofSeconds(30);

    private final TaskScheduler scheduler;
    private final ChestFunds funds;
    private final Cashier cashier;

    public ChestPayments(TaskScheduler scheduler, ChestFunds funds, Cashier cashier) {
        this.scheduler = scheduler;
        this.funds = funds;
        this.cashier = cashier;
    }

    void start() {
        this.scheduler.runAsyncTimer(task -> goOn(), Duration.ofSeconds(1), PERIOD);
    }

    private void goOn() {
        if (this.funds.isAvailable()) {
            this.funds.unfinished().thenAccept(open -> open.forEach(this::pay));
        }
    }

    /** Never fails: then it is decided later. */
    public CompletableFuture<Receipt> pay(ChestPayment payment) {
        return this.cashier
                .charge(payment.charge(), new Reservation() {
                    @Override
                    public CompletableFuture<Boolean> reserve() {
                        return ChestPayments.this.funds.reserve(payment);
                    }

                    @Override
                    public CompletableFuture<?> finish() {
                        return ChestPayments.this.funds.finish(payment);
                    }

                    @Override
                    public CompletableFuture<?> takeBack() {
                        return ChestPayments.this.funds.takeBack(payment);
                    }
                })
                .thenApply(receipt -> {
                    // More than anything costs goes back
                    if (receipt.outcome() == Outcome.PAID) this.cashier.payOut();
                    return receipt;
                });
    }
}
