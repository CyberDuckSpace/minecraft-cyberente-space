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

import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.random.RandomGenerator;

/** Draws what a Lucky Block does: first the kind, each as likely, then one of this kind, each as likely. */
public final class LuckyDraw {

    private final Map<LuckyKind, List<LuckyOutcome>> everywhere = new EnumMap<>(LuckyKind.class);
    private final Map<LuckyKind, List<LuckyOutcome>> atStart = new EnumMap<>(LuckyKind.class);

    /** @throws IllegalArgumentException if a kind has no outcome, or none for the start island */
    public LuckyDraw(Collection<LuckyOutcome> outcomes) {
        for (LuckyKind kind : LuckyKind.values()) {
            List<LuckyOutcome> all =
                    outcomes.stream().filter(outcome -> outcome.kind() == kind).toList();
            List<LuckyOutcome> gentle =
                    all.stream().filter(LuckyOutcome::atStart).toList();
            if (gentle.isEmpty()) throw new IllegalArgumentException("Nothing of the kind " + kind + " for the start");
            this.everywhere.put(kind, all);
            this.atStart.put(kind, gentle);
        }
    }

    public LuckyOutcome draw(RandomGenerator random, boolean isAtStart) {
        LuckyKind[] kinds = LuckyKind.values();
        List<LuckyOutcome> choice =
                (isAtStart ? this.atStart : this.everywhere).get(kinds[random.nextInt(kinds.length)]);
        return choice.get(random.nextInt(choice.size()));
    }
}
