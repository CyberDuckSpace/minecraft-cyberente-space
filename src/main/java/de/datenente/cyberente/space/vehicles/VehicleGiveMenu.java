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
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/**
 * The menu of {@code /vehicle give}: category, model, amount. In the end it runs the command, which knows the rights. Call on
 * the thread of the player.
 */
final class VehicleGiveMenu {

    static final List<Integer> AMOUNTS = List.of(1, 2, 4, 8, 16, 32);

    private static final int AMOUNT_COLUMNS = 3;

    private final VehicleCatalog catalog;
    private final MenuDialogs dialogs;
    private final Messages messages;

    VehicleGiveMenu(VehicleCatalog catalog, MenuDialogs dialogs, Messages messages) {
        this.catalog = catalog;
        this.dialogs = dialogs;
        this.messages = messages;
    }

    void categories(Player player) {
        List<ActionButton> buttons = new ArrayList<>();
        for (VehicleCategory category : this.catalog.offered()) {
            buttons.add(this.dialogs.button(
                    this.messages.text(category.nameKey()),
                    category.icon(),
                    (clicker, view) -> models(clicker, category)));
        }
        show(player, "menu.vehicle.give", buttons, MenuDialogs.COLUMNS, null);
    }

    void models(Player player, VehicleCategory category) {
        List<ActionButton> buttons = new ArrayList<>();
        for (String model : category.models()) {
            buttons.add(this.dialogs.button(
                    this.messages.text(
                            "menu.vehicle.model-entry",
                            category.name(model),
                            category.maxSpeedKmh(player, model),
                            category.places(model)),
                    category.icon(),
                    (clicker, view) -> chosen(clicker, category, model)));
        }
        show(player, category.nameKey(), buttons, MenuDialogs.COLUMNS, this::categories);
    }

    /** Whoever gets only one is not asked how many. */
    private void chosen(Player player, VehicleCategory category, String model) {
        if (player.hasPermission(VehicleGive.PERMISSION)) amounts(player, category, model);
        else run(player, category, model, 1);
    }

    private void amounts(Player player, VehicleCategory category, String model) {
        List<ActionButton> buttons = new ArrayList<>();
        for (int amount : AMOUNTS) {
            buttons.add(this.dialogs.button(
                    this.messages.text("menu.vehicle.give-amount", amount, category.name(model)),
                    category.icon(),
                    (clicker, view) -> run(clicker, category, model, amount)));
        }
        show(player, "menu.vehicle.give-amounts", buttons, AMOUNT_COLUMNS, clicker -> models(clicker, category));
    }

    private void run(Player player, VehicleCategory category, String model, int amount) {
        this.dialogs.run(player, String.join(" ", "vehicle", VehicleGive.WORD, category.id(), model, "" + amount));
    }

    private void show(
            Player player, String titleKey, List<ActionButton> buttons, int columns, @Nullable Consumer<Player> back) {
        ActionButton exit = back == null
                ? null
                : this.dialogs.button(this.messages.text("menu.back"), (clicker, view) -> back.accept(clicker));
        this.dialogs.show(player, this.messages.text(titleKey), List.of(), List.of(), buttons, columns, exit);
    }
}
