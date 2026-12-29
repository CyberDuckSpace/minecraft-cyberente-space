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

import de.datenente.cyberente.menu.MenuDialogs;
import de.datenente.cyberente.messages.Messages;
import io.papermc.paper.registry.data.dialog.ActionButton;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/**
 * Plain {@code /vehicle} while driving: everything this vehicle can do, for drivers without a mouse wheel and right click.
 *
 * @param <V> the kind of vehicle
 */
final class VehicleToolMenu<V extends Vehicle> {

    private static final int COLUMNS = 1;

    private final Fleet<V> fleet;
    private final MenuDialogs dialogs;
    private final Messages messages;
    private final Consumer<Player> controlMenu;

    VehicleToolMenu(Fleet<V> fleet, MenuDialogs dialogs, Consumer<Player> controlMenu) {
        this.fleet = fleet;
        this.dialogs = dialogs;
        this.messages = fleet.messages;
        this.controlMenu = controlMenu;
    }

    void show(V vehicle, Player driver) {
        if (this.fleet.drivenBy(driver) != vehicle) return;
        List<ActionButton> buttons = new ArrayList<>();
        for (VehicleTool tool : vehicle.tools().usable()) buttons.add(button(vehicle, tool));
        buttons.addAll(this.fleet.extraButtons(vehicle));
        buttons.add(this.dialogs.button(
                this.messages.text("controls.button"),
                Material.COMPARATOR,
                (clicker, view) -> this.controlMenu.accept(clicker)));
        buttons.add(
                this.dialogs.button(this.messages.text("ship.menu.close"), Material.BARRIER, (clicker, view) -> {}));
        this.dialogs.show(
                driver, this.messages.text("vehicle.menu.title"), List.of(), List.of(), buttons, COLUMNS, null);
    }

    private ActionButton button(V vehicle, VehicleTool tool) {
        return this.dialogs.button(
                this.messages.text(tool.label().get(), tool.count().getAsInt()),
                tool.action().icon(),
                (clicker, view) -> {
                    if (this.fleet.drivenBy(clicker) != vehicle) return;
                    // A trip can have begun since
                    if (vehicle.tools().usable().contains(tool)) vehicle.tools().useOnce(clicker, tool);
                    if (!tool.action().opensWindow()) show(vehicle, clicker);
                });
    }
}
