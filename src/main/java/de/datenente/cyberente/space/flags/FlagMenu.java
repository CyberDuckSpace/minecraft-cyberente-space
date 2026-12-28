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
package de.datenente.cyberente.space.flags;

import de.datenente.cyberente.menu.MenuDialogs;
import de.datenente.cyberente.messages.Messages;
import io.papermc.paper.dialog.DialogResponseView;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.registry.data.dialog.input.SingleOptionDialogInput;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/** The flags in the quick menu: get an item, remove a flag, list them. Its buttons run {@code /flag}. */
final class FlagMenu {

    private final MenuDialogs dialogs;
    private final Messages messages;
    private final FlagDesigns designs;
    private final Consumer<Player> back;

    /** @param back opens the menu before this one */
    FlagMenu(MenuDialogs dialogs, Messages messages, FlagDesigns designs, Consumer<Player> back) {
        this.dialogs = dialogs;
        this.messages = messages;
        this.designs = designs;
        this.back = back;
    }

    /** Call on the thread of the player. */
    void open(Player player) {
        List<ActionButton> buttons = List.of(
                this.dialogs.button(this.messages.text("menu.flag.get"), Material.WHITE_BANNER, this::giveFlag),
                this.dialogs.button(
                        this.messages.text("menu.flag.remove"),
                        Material.SHEARS,
                        (clicker, view) -> this.dialogs.run(clicker, "flag remove")),
                this.dialogs.button(
                        this.messages.text("menu.flag.list"),
                        Material.FILLED_MAP,
                        (clicker, view) -> this.dialogs.run(clicker, "flag list")));
        this.dialogs.showSubmenu(
                player, "menu.flag.title", List.of(), inputs(), buttons, MenuDialogs.COLUMNS, this.back);
    }

    private List<DialogInput> inputs() {
        List<SingleOptionDialogInput.OptionEntry> choices = new ArrayList<>();
        for (FlagDesign design : this.designs.all()) {
            Component display = Component.text(design.name());
            choices.add(SingleOptionDialogInput.OptionEntry.create(design.id(), display, choices.isEmpty()));
        }
        List<SingleOptionDialogInput.OptionEntry> sizes = new ArrayList<>();
        for (String size : FlagItem.Size.NAMES) {
            boolean initial = size.equals(FlagItem.Size.DEFAULT.label());
            sizes.add(SingleOptionDialogInput.OptionEntry.create(size, Component.text(size), initial));
        }
        List<DialogInput> inputs = new ArrayList<>();
        if (!choices.isEmpty()) {
            inputs.add(DialogInput.singleOption("design", this.messages.text("menu.flag.design"), choices)
                    .width(MenuDialogs.INPUT_WIDTH)
                    .build());
        }
        inputs.add(DialogInput.singleOption("size", this.messages.text("menu.flag.size"), sizes)
                .width(MenuDialogs.INPUT_WIDTH)
                .build());
        inputs.add(DialogInput.numberRange("amount", this.messages.text("menu.flag.amount"), 1, FlagCommand.MAX_AMOUNT)
                .step(1f)
                .initial(1f)
                .width(MenuDialogs.INPUT_WIDTH)
                .build());
        return inputs;
    }

    private void giveFlag(Player player, DialogResponseView view) {
        String design = view.getText("design");
        String size = view.getText("size");
        Float amount = view.getFloat("amount");
        if (design == null || size == null) return;
        int count = amount == null ? 1 : Math.round(amount);
        this.dialogs.run(player, "flag item " + design + " " + size + " " + count);
    }
}
