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
package de.datenente.cyberente.space.vehicles.ship;

import de.datenente.cyberente.space.vehicles.controls.VehicleAction;
import de.datenente.cyberente.space.vehicles.controls.VehicleTool;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import org.bukkit.entity.Player;

/** The way to the cargo boxes of a ship without a hold of its own; only there while boxes are in it. */
public final class CargoDoor {

    /** Of the tool: how many boxes there are, not how much room. */
    public static final String LABEL = "ship.tool.cargo";

    private final Ship ship;

    public CargoDoor(Ship ship) {
        this.ship = ship;
    }

    private boolean isUsed() {
        return this.ship.services().cargo().count(this.ship) > 0;
    }

    public VehicleTool tool() {
        return VehicleTool.of(
                        VehicleAction.HOLD, () -> this.ship.services().cargo().count(this.ship), this::show)
                .labelled(LABEL)
                .when(this::isUsed);
    }

    public Optional<Consumer<Player>> hold() {
        return isUsed() ? Optional.of(this::show) : Optional.empty();
    }

    private void show(Player player) {
        this.ship.services().cargo().show(player, this.ship, List.of(), null);
    }
}
