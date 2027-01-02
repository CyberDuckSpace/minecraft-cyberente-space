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
package de.datenente.cyberente.space.stakes;

import de.datenente.cyberente.space.payments.Cashier.Charge;
import java.util.UUID;

/** What somebody pays to play along. */
record Stake(UUID id, GameId game, UUID player, long amount) {

    static Stake of(GameId game, UUID player, long amount) {
        return new Stake(UUID.randomUUID(), game, player, amount);
    }

    Charge charge() {
        return new Charge(this.player, this.amount, this.game.kind().paid(), key());
    }

    /** With a word from the time when there were only races: open payments are found by it. */
    private String key() {
        return "space:race:" + this.id;
    }

    /** Of the payout when they get it back. */
    String backKey() {
        return key() + ":back";
    }
}
