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
import de.datenente.cyberente.quickmenu.QuickMenu;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/** The car menu behind a button of the {@link QuickMenu}: get the item, model, colour and horn. Call on the player's thread. */
public final class CarMenu {

    /** Columns of the car colors (12 colors). */
    static final int COLOR_COLUMNS = 3;

    private final MenuDialogs dialogs;
    private final Messages messages;

    /** Knows the player's current model, colour and horn. */
    private final CarGarage garage;

    /** Knows the spaceships, which are only shown. */
    private final ShipHangar hangar;

    /** Opens the main menu. */
    private final Consumer<Player> back;

    /** Where players choose their keys. */
    private final Consumer<Player> controlMenu;

    public CarMenu(
            MenuDialogs dialogs,
            Messages messages,
            CarGarage garage,
            ShipHangar hangar,
            Consumer<Player> back,
            Consumer<Player> controlMenu) {
        this.dialogs = dialogs;
        this.messages = messages;
        this.garage = garage;
        this.hangar = hangar;
        this.back = back;
        this.controlMenu = controlMenu;
    }

    /**
     * {@code /vehicle}: choose model, colour and horn (shown on top) and get such a car. Call on the player's thread.
     */
    public void carMenu(Player player) {
        CarData chosen = this.garage.chosenBy(player);
        String model = this.messages.raw(
                VehicleCommand.MODEL_NAME_PREFIX + chosen.model().id());
        String color = this.messages.raw(CarColors.NAME_PREFIX + chosen.color());
        String horn = this.messages.raw(chosen.horn().messageKey());
        List<DialogBody> body =
                List.of(DialogBody.plainMessage(this.messages.text("menu.vehicle.current", model, color, horn)));
        List<ActionButton> buttons = new ArrayList<>();
        if (player.hasPermission(VehicleCommand.GET_PERMISSION)) {
            buttons.add(this.dialogs.button(
                    this.messages.text("menu.vehicle.get"), CarItem.icon(chosen), (clicker, view) -> fetch(clicker)));
        }
        buttons.addAll(List.of(
                this.dialogs.button(
                        this.messages.text("menu.vehicle.model"),
                        Material.CHEST_MINECART,
                        (clicker, view) -> modelMenu(clicker)),
                this.dialogs.button(
                        this.messages.text("menu.vehicle.color"),
                        Material.BRUSH,
                        (clicker, view) -> colorMenu(clicker)),
                this.dialogs.button(
                        this.messages.text("menu.vehicle.horn"),
                        Material.GOAT_HORN,
                        (clicker, view) -> hornMenu(clicker)),
                this.dialogs.button(
                        this.messages.text("controls.button"),
                        Material.COMPARATOR,
                        (clicker, view) -> this.controlMenu.accept(clicker))));
        this.dialogs.showSubmenu(player, "menu.vehicle.title", body, List.of(), buttons, 1, this.back);
    }

    /** The menu may be older than the rights of the player. */
    private void fetch(Player player) {
        if (player.hasPermission(VehicleCommand.GET_PERMISSION)) this.garage.fetch(player);
    }

    /**
     * The car models, the current one marked; a click chooses one and goes back to the car menu. The spaceships are listed
     * below, a click tells where to get them.
     */
    public void modelMenu(Player player) {
        CarData chosen = this.garage.chosenBy(player);
        String current = chosen.model().id();
        List<ActionButton> buttons = new ArrayList<>();
        for (CarModel model : this.garage.models()) {
            String id = model.id();
            Component label = this.messages.text(
                    id.equals(current) ? "menu.vehicle.model-selected" : "menu.vehicle.model-entry",
                    this.messages.raw(VehicleCommand.MODEL_NAME_PREFIX + id),
                    this.garage.maxSpeedKmh(player, model),
                    model.places());
            buttons.add(this.dialogs.button(
                    label,
                    CarItem.icon(new CarData(model, chosen.color(), chosen.horn())),
                    (clicker, view) -> choose(clicker, "vehicle model " + id)));
        }
        for (ShipKind ship : this.hangar.kinds()) {
            Component label = this.messages.text(
                    "menu.vehicle.ship-entry",
                    this.hangar.name(ship),
                    this.hangar.maxSpeedKmh(ship),
                    this.hangar.places(ship));
            buttons.add(this.dialogs.button(
                    label, ShipItems.icon(ship), (clicker, view) -> this.hangar.refer(clicker, ship)));
        }
        ActionButton back = this.dialogs.button(
                this.messages.text("menu.back"), Material.ARROW, (clicker, view) -> carMenu(clicker));
        this.dialogs.show(
                player,
                this.messages.text("menu.vehicle.models"),
                List.of(),
                List.of(),
                buttons,
                MenuDialogs.COLUMNS,
                back);
    }

    /** The car colours, the current one marked; a click chooses one and goes back to the car menu. */
    public void colorMenu(Player player) {
        String current = this.garage.chosenBy(player).color();
        List<ActionButton> buttons = new ArrayList<>();
        for (String color : CarColors.NAMES) {
            Component label = selected(CarColors.NAME_PREFIX + color, color.equals(current));
            buttons.add(this.dialogs.button(
                    label, dye(color), (clicker, view) -> choose(clicker, "vehicle color " + color)));
        }
        ActionButton back = this.dialogs.button(
                this.messages.text("menu.back"), Material.ARROW, (clicker, view) -> carMenu(clicker));
        this.dialogs.show(
                player, this.messages.text("menu.vehicle.colors"), List.of(), List.of(), buttons, COLOR_COLUMNS, back);
    }

    private static Material dye(String color) {
        Material dye = Material.matchMaterial(color + "_dye");
        return dye == null ? Material.BRUSH : dye;
    }

    /** The name behind the key, with a tick if it is the player's current choice. */
    Component selected(String nameKey, boolean current) {
        return current
                ? this.messages.text("menu.vehicle.selected", this.messages.raw(nameKey))
                : this.messages.text(nameKey);
    }

    /** Runs the choosing command (it answers in the chat) and shows the car menu with the new choice. */
    void choose(Player player, String command) {
        this.dialogs.run(player, command);
        carMenu(player);
    }

    /** One button per horn, the current one marked; a click chooses it, plays it and shows the menu again. */
    public void hornMenu(Player player) {
        HornKind current = this.garage.chosenBy(player).horn();
        List<ActionButton> buttons = new ArrayList<>();
        for (HornKind kind : HornKind.values()) {
            Component label = selected(kind.messageKey(), kind == current);
            buttons.add(this.dialogs.button(label, Material.GOAT_HORN, (clicker, view) -> chooseHorn(clicker, kind)));
        }
        List<DialogBody> body = List.of(DialogBody.plainMessage(this.messages.text("menu.vehicle.horn-hint")));
        ActionButton back = this.dialogs.button(
                this.messages.text("menu.back"), Material.ARROW, (clicker, view) -> carMenu(clicker));
        this.dialogs.show(
                player, this.messages.text("menu.vehicle.horns"), body, List.of(), buttons, MenuDialogs.COLUMNS, back);
    }

    void chooseHorn(Player player, HornKind kind) {
        this.dialogs.run(player, "vehicle horn " + kind.id());
        hornMenu(player);
    }
}
