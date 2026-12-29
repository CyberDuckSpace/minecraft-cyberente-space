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

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * How a race ended.
 *
 * @param stakes what is in the pot
 * @param ranking who arrived, the first one first; at least one
 * @param drivers how many started
 * @param prize what the server adds
 */
record Settlement(UUID race, List<UUID> stakes, List<UUID> ranking, int drivers, long prize) {

    Settlement {
        stakes = List.copyOf(stakes);
        ranking = List.copyOf(ranking);
    }

    /** What everybody gets who gets something. The prize is shared like the pot. */
    Map<UUID, Long> gains(long pot) {
        List<Long> ofPot = PotShares.split(pot, this.drivers, this.ranking.size());
        List<Long> ofPrize = PotShares.split(this.prize, this.drivers, this.ranking.size());
        Map<UUID, Long> gains = new LinkedHashMap<>();
        for (int place = 0; place < ofPot.size(); place++) {
            long gain = ofPot.get(place) + ofPrize.get(place);
            if (gain > 0) gains.put(this.ranking.get(place), gain);
        }
        return gains;
    }

    /** Of the payout; the same for every try, so everybody is paid once. */
    String key(UUID player) {
        return "space:race:win:" + this.race + ":" + player;
    }
}
