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
package de.datenente.cyberente.space.vehicles.controls;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * Which input does what. It knows no vehicle: what one does not have is skipped, so the same layout works for all of a
 * {@link ControlGroup}.
 *
 * @param actions what is on an input; the vehicle takes the first one it has
 */
public record ControlLayout(Map<VehicleInput, List<VehicleAction>> actions) {

    static final ControlLayout EMPTY = new ControlLayout(Map.of());

    public ControlLayout {
        actions = Map.copyOf(actions);
    }

    /** The same one with something else on this input. */
    public ControlLayout with(VehicleInput input, VehicleAction... actions) {
        Map<VehicleInput, List<VehicleAction>> all = new EnumMap<>(VehicleInput.class);
        all.putAll(this.actions);
        all.put(input, List.of(actions));
        return new ControlLayout(all);
    }

    /** @param has what the vehicle can do at the moment */
    public Optional<VehicleAction> on(VehicleInput input, Predicate<VehicleAction> has) {
        return this.actions.getOrDefault(input, List.of()).stream().filter(has).findFirst();
    }

    /** What is on the slots, without gaps for what is missing. */
    public List<VehicleAction> slots(Predicate<VehicleAction> has) {
        return VehicleInput.SLOTS.stream()
                .flatMap(slot -> on(slot, has).stream())
                .distinct()
                .toList();
    }
}
