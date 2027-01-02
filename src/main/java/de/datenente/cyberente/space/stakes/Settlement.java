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

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The pot of a game that is over, with at least one winner.
 *
 * @param stakes what is in the pot
 */
record Settlement(GameId game, List<UUID> stakes, GameResult result) {

    Settlement {
        stakes = List.copyOf(stakes);
    }

    /** What everybody gets who gets something. */
    Map<UUID, Long> gains(long pot) {
        List<UUID> winners = this.result.winners();
        List<Long> ofPot = this.result.split().split(pot, winners.size());
        List<Long> ofPrize = this.result.split().split(this.result.prize(), winners.size());
        Map<UUID, Long> gains = new LinkedHashMap<>();
        for (int place = 0; place < ofPot.size(); place++) {
            long gain = ofPot.get(place) + ofPrize.get(place);
            if (gain > 0) gains.put(winners.get(place), gain);
        }
        return gains;
    }

    /** Of the payout; the same for every try, so everybody is paid once. */
    String key(UUID player) {
        return "space:race:win:" + this.game.id() + ":" + player;
    }
}
