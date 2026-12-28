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
package de.datenente.cyberente.space.vehicles;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Which input does what in one vehicle. It is the same for every driver; a choice of their own can replace it here later.
 *
 * @param keys the actions with an input of their own
 * @param hotbar what a right click does, by the chosen slot; empty if drivers keep their hotbar
 */
record VehicleControls(Map<VehicleKey, VehicleTool> keys, List<VehicleTool> hotbar) {

    /** Where the horn is without a hotbar, the usual one first. */
    private static final List<VehicleKey> HORN_KEYS = List.of(VehicleKey.JUMP, VehicleKey.SWAP_HANDS);

    VehicleControls {
        keys = Map.copyOf(keys);
        hotbar = List.copyOf(hotbar);
    }

    /** The driver keeps their hotbar: the horn takes the first key that is free. */
    static VehicleControls byKeys(Map<VehicleKey, VehicleTool> keys, VehicleTool horn) {
        Map<VehicleKey, VehicleTool> all = new EnumMap<>(VehicleKey.class);
        all.putAll(keys);
        HORN_KEYS.stream().filter(key -> !keys.containsKey(key)).findFirst().ifPresent(key -> all.put(key, horn));
        return new VehicleControls(all, List.of());
    }

    /** The slots of the hotbar choose what a right click does, the horn is the last one. */
    static VehicleControls byHotbar(Map<VehicleKey, VehicleTool> keys, List<VehicleTool> tools, VehicleTool horn) {
        List<VehicleTool> hotbar = new ArrayList<>(tools);
        hotbar.add(horn);
        return new VehicleControls(keys, hotbar);
    }
}
