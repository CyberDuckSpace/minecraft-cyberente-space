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
package de.datenente.cyberente.space.rounds;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class RoundScoreTest {

    private static final UUID A = new UUID(0, 1);
    private static final UUID B = new UUID(0, 2);
    private static final UUID C = new UUID(0, 3);

    private static RoundScore running(RoundRule rule) {
        RoundScore score = new RoundScore(rule, List.of(A, B, C));
        score.start();
        return score;
    }

    @Test
    void nothingCountsBeforeTheStart() {
        RoundScore score = new RoundScore(RoundRule.FIRST, List.of(A, B));
        score.done(A);
        score.point(A);
        score.out(B);
        score.start();
        assertEquals(Optional.empty(), score.decide());
        assertEquals(0, score.points(A));
    }

    @Test
    void theFirstWins() {
        RoundScore score = running(RoundRule.FIRST);
        assertEquals(Optional.empty(), score.decide());
        score.done(B);
        assertEquals(Optional.of(List.of(B)), score.decide());
        assertEquals(List.of(), running(RoundRule.FIRST).atTheEnd());
    }

    @Test
    void whoDoesItInTheSameSecondWinsTogether() {
        RoundScore score = running(RoundRule.FIRST);
        score.done(C);
        score.done(A);
        score.done(C);
        assertEquals(Optional.of(List.of(C, A)), score.decide());
    }

    @Test
    void theLastOneWins() {
        RoundScore score = running(RoundRule.LAST);
        score.out(A);
        assertEquals(Optional.empty(), score.decide());
        score.out(C);
        assertEquals(Optional.of(List.of(B)), score.decide());
    }

    @Test
    void ifTheLastOnesFallTogetherTheyShare() {
        RoundScore score = running(RoundRule.LAST);
        score.out(A);
        score.decide();
        score.out(B);
        score.out(C);
        assertEquals(Optional.of(List.of(B, C)), score.decide());
    }

    @Test
    void whoIsLeftAtTheEndShares() {
        RoundScore score = running(RoundRule.LAST);
        score.out(B);
        assertEquals(List.of(A, C), score.atTheEnd());
    }

    @Test
    void theMostPointsWin() {
        RoundScore score = running(RoundRule.MOST);
        score.point(A);
        score.point(B);
        score.point(B);
        assertEquals(Optional.empty(), score.decide());
        assertEquals(List.of(B), score.atTheEnd());
        score.point(A);
        assertEquals(List.of(A, B), score.atTheEnd());
    }

    @Test
    void withoutAPointNobodyWins() {
        assertEquals(List.of(), running(RoundRule.MOST).atTheEnd());
    }

    @Test
    void whoLeavesWinsNothing() {
        RoundScore score = running(RoundRule.FIRST);
        score.done(A);
        score.leave(A);
        assertEquals(Optional.empty(), score.decide());
        score.leave(B);
        assertEquals(Optional.of(List.of(C)), score.decide());
        score.leave(C);
        assertEquals(Optional.of(List.of()), score.decide());
    }
}
