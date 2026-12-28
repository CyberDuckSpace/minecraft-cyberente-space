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

import java.util.List;
import java.util.Optional;
import org.bukkit.entity.Player;

/**
 * What only one kind of {@link Ship} can do. Everything runs on the region of the ship; clicks only arrive while the
 * pilot flies by hand.
 */
interface ShipAbility {

    /** A ship that only flies. */
    ShipAbility NONE = new ShipAbility() {};

    /** What a left click does, with every tool. */
    default Optional<VehicleTool> weapon() {
        return Optional.empty();
    }

    /** What a right click can do, besides the horn; the first one is chosen when somebody gets in. */
    default List<VehicleTool> tools() {
        return List.of();
    }

    /** The animals on board, if this ship takes any. */
    default Optional<AnimalBoxes> animals() {
        return Optional.empty();
    }

    /**
     * Somebody next to the standing ship clicks it while sneaking.
     *
     * @return false if the ship is packed as usual
     */
    default boolean open(Player player) {
        return false;
    }

    /** Every tick with a pilot. */
    default void tick(Player pilot) {}

    /** Every tick, also while the ship is parked. */
    default void watch() {}

    /** A trip begins or somebody else flies. */
    default void stop() {}

    /** The ship loses its body, is packed or changes the world: everything it holds is in its root afterwards. */
    default void close() {}

    /** The key of the line above the hotbar: {0} is the speed, {1} the height, {2} the {@link #statusCount}. */
    default String statusKey(Player pilot) {
        return "ufo.status";
    }

    default int statusCount() {
        return load();
    }

    /** How many stacks or animals are in it. */
    default int load() {
        return 0;
    }
}
