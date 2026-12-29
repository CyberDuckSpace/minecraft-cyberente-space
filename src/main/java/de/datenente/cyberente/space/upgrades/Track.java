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
package de.datenente.cyberente.space.upgrades;

import java.util.List;
import java.util.Optional;
import java.util.function.BooleanSupplier;

/**
 * What each level of a device brings and costs. While it is switched off no level counts, whatever is saved in the items.
 *
 * @param <T> the values of a level
 */
public final class Track<T> {

    /** One level: its values and what it costs to get there. */
    public record Step<T>(T value, Price price) {}

    private final List<Step<T>> steps;
    private final BooleanSupplier enabled;

    /** @param steps the first one is level 1 */
    public Track(List<Step<T>> steps, BooleanSupplier enabled) {
        this.steps = List.copyOf(steps);
        this.enabled = enabled;
    }

    /** For something that has no levels. */
    public static <T> Track<T> none() {
        return new Track<>(List.of(), () -> false);
    }

    public boolean isOn() {
        return !this.steps.isEmpty() && this.enabled.getAsBoolean();
    }

    /** Empty if the usual values count. A level the file no longer has is the highest one. */
    public Optional<T> at(int level) {
        if (level <= 0 || !isOn()) return Optional.empty();
        return Optional.of(
                this.steps.get(Math.min(level, this.steps.size()) - 1).value());
    }

    List<Price> prices() {
        return this.steps.stream().map(Step::price).toList();
    }
}
