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
package de.datenente.cyberente.space.missions;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;

import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class PartyShareTest {

    @Test
    void allSharesTogetherAreTheWhole() {
        for (int parts = 1; parts <= 8; parts++) {
            for (int amount = 0; amount <= 50; amount++) {
                int players = parts;
                int whole = amount;
                int sum = IntStream.range(0, parts)
                        .map(part -> new PartyShare(part, players).of(whole))
                        .sum();
                assertEquals(amount, sum, amount + " for " + parts);
            }
        }
    }

    @Test
    void whatIsLeftOverGoesToTheFirst() {
        assertEquals(4, new PartyShare(0, 3).of(10));
        assertEquals(3, new PartyShare(1, 3).of(10));
        assertEquals(3, new PartyShare(2, 3).of(10));
    }

    @Test
    void kindsWithoutAShareAreNotInIt() {
        MissionItem item = mock();
        MissionStage stage = new MissionStage(2, 8, 100, 5, List.of(new MissionStage.Reward(item, 1)));
        assertEquals(
                new MissionStage(2, 8, 50, 3, List.of(new MissionStage.Reward(item, 1))),
                new PartyShare(0, 2).of(stage));
        assertEquals(new MissionStage(2, 8, 50, 2, List.of()), new PartyShare(1, 2).of(stage));
        assertEquals(stage, PartyShare.WHOLE.of(stage));
    }

    @Test
    void thereIsNoShareBehindTheLast() {
        assertThrows(IllegalArgumentException.class, () -> new PartyShare(2, 2));
        assertThrows(IllegalArgumentException.class, () -> new PartyShare(-1, 2));
    }

    @Test
    void theItemWithMoneyIsSharedAsWell() {
        MissionStage stage = new MissionStage(3, 8, 0, 0, List.of(), new Distance(300, 500), 25);
        assertEquals(13, new PartyShare(0, 2).of(stage).coinItem());
        assertEquals(12, new PartyShare(1, 2).of(stage).coinItem());
        assertEquals(25, PartyShare.WHOLE.of(stage).coinItem());
    }
}
