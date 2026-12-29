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

import de.datenente.cyberente.menu.Menu;
import de.datenente.cyberente.menu.MenuAnswers;
import de.datenente.cyberente.menu.MenuEntry;
import de.datenente.cyberente.menu.MenuInput;
import de.datenente.cyberente.menu.MenuInput.Option;
import de.datenente.cyberente.menu.Menus;
import de.datenente.cyberente.messages.Messages;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/** The flags in the quick menu: get an item, remove a flag, list them. Its buttons run {@code /flag}. */
final class FlagMenu {

    private static final String DESIGN = "design";
    private static final String SIZE = "size";
    private static final String AMOUNT = "amount";

    private final Menus menus;
    private final Messages messages;
    private final FlagDesigns designs;
    private final Consumer<Player> back;

    /** @param back opens the menu before this one */
    FlagMenu(Menus menus, Messages messages, FlagDesigns designs, Consumer<Player> back) {
        this.menus = menus;
        this.messages = messages;
        this.designs = designs;
        this.back = back;
    }

    /** Call on the thread of the player. */
    void open(Player player) {
        this.menus.show(
                player,
                Menu.list(this.messages.text("menu.flag.title"))
                        .button(MenuEntry.of(
                                this.messages.text("menu.flag.get"), Material.WHITE_BANNER, this::chooseFlag))
                        .button(MenuEntry.of(
                                this.messages.text("menu.flag.remove"),
                                Material.SHEARS,
                                clicker -> clicker.performCommand("flag remove")))
                        .button(MenuEntry.of(
                                this.messages.text("menu.flag.list"),
                                Material.FILLED_MAP,
                                clicker -> clicker.performCommand("flag list")))
                        .back(this.back)
                        .build());
    }

    /** With a way back, because closing a page would count as a click on its button. */
    private void chooseFlag(Player player) {
        Menu.Builder menu = Menu.list(this.messages.text("menu.flag.get"))
                .button(MenuEntry.withAnswers(
                        this.messages.text("menu.flag.get"), Material.WHITE_BANNER, FlagMenu::giveFlag))
                .back(this::open);
        inputs().forEach(menu::input);
        this.menus.show(player, menu.build());
    }

    private List<MenuInput> inputs() {
        List<Option> choices = this.designs.all().stream()
                .map(design -> new Option(design.id(), Component.text(design.name())))
                .toList();
        List<Option> sizes = FlagItem.Size.NAMES.stream()
                .map(size -> new Option(size, Component.text(size)))
                .toList();
        List<MenuInput> inputs = new ArrayList<>();
        if (!choices.isEmpty()) {
            Component label = this.messages.text("menu.flag.design");
            inputs.add(new MenuInput.Choice(
                    DESIGN, label, choices, choices.getFirst().id()));
        }
        inputs.add(
                new MenuInput.Choice(SIZE, this.messages.text("menu.flag.size"), sizes, FlagItem.Size.DEFAULT.label()));
        inputs.add(
                new MenuInput.Range(AMOUNT, this.messages.text("menu.flag.amount"), 1, FlagCommand.MAX_AMOUNT, 1, 1));
        return inputs;
    }

    private static void giveFlag(Player player, MenuAnswers answers) {
        String design = answers.text(DESIGN).orElse(null);
        String size = answers.text(SIZE).orElse(null);
        if (design == null || size == null) return;
        long count = Math.round(answers.number(AMOUNT).orElse(1));
        player.performCommand("flag item " + design + " " + size + " " + count);
    }
}
