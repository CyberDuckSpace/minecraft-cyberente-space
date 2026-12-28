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
import io.papermc.paper.registry.data.dialog.ActionButton;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/** Plain {@code /vehicle} in a spaceship: everything this ship can do, for pilots without a mouse wheel and right click. */
final class ShipToolMenu {

    private static final int COLUMNS = 1;

    private final ShipFleet fleet;
    private final ShipMenu menu;
    private final MenuDialogs dialogs;

    ShipToolMenu(ShipFleet fleet, ShipMenu menu, MenuDialogs dialogs) {
        this.fleet = fleet;
        this.menu = menu;
        this.dialogs = dialogs;
    }

    void show(Ship ship, Player pilot) {
        if (this.fleet.drivenBy(pilot) != ship) return;
        List<ActionButton> buttons = new ArrayList<>();
        for (ShipTool tool : ship.tools().usable()) buttons.add(button(ship, tool));
        this.menu.animalsButton(ship).ifPresent(buttons::add);
        buttons.add(this.dialogs.button(
                this.fleet.messages.text("ship.menu.close"), Material.BARRIER, (clicker, view) -> {}));
        this.dialogs.show(
                pilot, this.fleet.messages.text("ship.menu.title"), List.of(), List.of(), buttons, COLUMNS, null);
    }

    private ActionButton button(Ship ship, ShipTool tool) {
        return this.dialogs.button(
                this.fleet.messages.text(tool.label().get(), tool.count().getAsInt()),
                tool.action().icon(),
                (clicker, view) -> {
                    if (this.fleet.drivenBy(clicker) != ship) return;
                    ship.tools().useOnce(clicker, tool);
                    if (!tool.action().opensWindow()) show(ship, clicker);
                });
    }
}
