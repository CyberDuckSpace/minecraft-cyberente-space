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

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Function;

/**
 * What the levels of a {@link Device} bring and cost. While it is switched off no level counts, whatever is saved in the items.
 *
 * @param <T> how strong it is, for example {@link GunPower}
 */
public final class Track<T> {

    /** One level of a value: its figures and what it costs to get there. */
    public record Step(Map<Figure, Double> figures, Price price) {

        public Step {
            figures = Map.copyOf(figures);
        }
    }

    private final Device device;
    private final Map<DeviceValue, List<Step>> steps;
    private final BooleanSupplier enabled;
    private final Function<Strength, T> strength;

    /**
     * @param steps of each value, the first one is level 1; a value without any cannot get better
     * @param strength makes the figures one thing
     */
    public Track(
            Device device,
            Map<DeviceValue, List<Step>> steps,
            BooleanSupplier enabled,
            Function<Strength, T> strength) {
        this.device = device;
        this.steps = Map.copyOf(steps);
        this.enabled = enabled;
        this.strength = strength;
    }

    public Device device() {
        return this.device;
    }

    public boolean isOn() {
        return this.enabled.getAsBoolean() && this.steps.values().stream().anyMatch(levels -> !levels.isEmpty());
    }

    /** As usual without levels. A level the file no longer has is the highest one. */
    public T at(Levels levels) {
        if (!isOn()) return this.strength.apply(Strength.USUAL);
        Map<Figure, Double> figures = new HashMap<>();
        for (DeviceValue value : this.device.values()) {
            int level = level(value, levels);
            if (level > 0) figures.putAll(steps(value).get(level - 1).figures());
        }
        return this.strength.apply(new Strength(figures));
    }

    /** What of the saved level there is. */
    int level(DeviceValue value, Levels levels) {
        return Math.min(levels.of(value), steps(value).size());
    }

    List<Step> steps(DeviceValue value) {
        return this.steps.getOrDefault(value, List.of());
    }
}
