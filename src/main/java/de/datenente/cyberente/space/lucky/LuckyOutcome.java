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

/**
 * What a Lucky Block can do.
 *
 * @param id for its text
 * @param atStart whether it may happen around the start island
 * @param effect on the thread of the player who opened the block
 */
public record LuckyOutcome(String id, LuckyKind kind, boolean atStart, Effect effect) {

    private static final String TEXT_PREFIX = "lucky.outcome.";

    /** Does it. */
    @FunctionalInterface
    public interface Effect {
        void apply(Opening opening);
    }

    static LuckyOutcome everywhere(String id, LuckyKind kind, Effect effect) {
        return new LuckyOutcome(id, kind, true, effect);
    }

    /** It would change the start island. */
    static LuckyOutcome farOut(String id, LuckyKind kind, Effect effect) {
        return new LuckyOutcome(id, kind, false, effect);
    }

    public String textKey() {
        return TEXT_PREFIX + this.id;
    }
}
