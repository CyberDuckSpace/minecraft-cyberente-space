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
package de.datenente.cyberente.space.lucky;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class LuckyDrawTest {

    private static final int DRAWS = 30_000;

    @Test
    void everyKindHasAtLeastTenOutcomesWithTheirOwnName() {
        List<LuckyOutcome> all = LuckyOutcomes.all();
        Map<LuckyKind, Long> counts =
                all.stream().collect(Collectors.groupingBy(LuckyOutcome::kind, Collectors.counting()));
        for (LuckyKind kind : LuckyKind.values()) assertTrue(counts.get(kind) >= 10, kind + ": " + counts);
        assertEquals(all.size(), all.stream().map(LuckyOutcome::id).distinct().count());
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void everyKindComesAThirdOfTheTime(boolean isAtStart) {
        LuckyDraw draw = new LuckyDraw(LuckyOutcomes.all());
        Random random = new Random(7);
        Map<LuckyKind, Integer> counts = new EnumMap<>(LuckyKind.class);
        for (int i = 0; i < DRAWS; i++)
            counts.merge(draw.draw(random, isAtStart).kind(), 1, Integer::sum);
        counts.forEach((kind, count) -> assertEquals(1 / 3.0, count / (double) DRAWS, 0.02, kind.name()));
    }

    @Test
    void everythingCanHappenButNotAtTheStart() {
        LuckyDraw draw = new LuckyDraw(LuckyOutcomes.all());
        Random random = new Random(7);
        Set<LuckyOutcome> farOut = new HashSet<>();
        for (int i = 0; i < DRAWS; i++) {
            farOut.add(draw.draw(random, false));
            assertTrue(draw.draw(random, true).atStart());
        }
        assertEquals(Set.copyOf(LuckyOutcomes.all()), farOut);
        List<String> gentle = LuckyOutcomes.all().stream()
                .filter(LuckyOutcome::atStart)
                .map(LuckyOutcome::id)
                .toList();
        for (String id : List.of("lava", "trapdoor", "meteors", "chest")) assertFalse(gentle.contains(id), id);
    }

    @Test
    void aKindWithoutAnythingIsAMistake() {
        List<LuckyOutcome> onlyGood = List.of(LuckyOutcome.everywhere("x", LuckyKind.GOOD, opening -> {}));
        assertThrows(IllegalArgumentException.class, () -> new LuckyDraw(onlyGood));
    }
}
