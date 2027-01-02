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
package de.datenente.cyberente.space.menus;

import de.datenente.cyberente.menu.Menu;
import de.datenente.cyberente.menu.MenuEntry;
import de.datenente.cyberente.menu.MenuIcon;
import de.datenente.cyberente.menu.MenuInput;
import de.datenente.cyberente.menu.Menus;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.platform.BedrockPlayers;
import de.datenente.cyberente.scheduler.TaskScheduler;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalLong;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.regex.Pattern;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/**
 * What the menus of storage, auction house and pickup orders have in common. Everything on the player's thread. A menu can
 * stay open for long, so every click has to ask again what is allowed and still there.
 */
public final class Windows {

    private static final String INPUT = "text";
    private static final int MAX_LENGTH = 13;

    /** Up to 10 digits; dots only between thousands. */
    private static final Pattern AMOUNT = Pattern.compile("\\d{1,10}|\\d{1,3}(\\.\\d{3}){1,3}");

    private final TaskScheduler scheduler;
    private final Messages messages;
    private final Menus menus;

    /** @param menus see {@link SpaceMenus#trade} */
    public Windows(TaskScheduler scheduler, Messages messages, Menus menus) {
        this.scheduler = scheduler;
        this.messages = messages;
        this.menus = menus;
    }

    public MenuEntry button(Component label, Material icon, Consumer<Player> onClick) {
        return MenuEntry.of(label, icon, onClick);
    }

    public MenuEntry button(Component label, MenuIcon icon, Consumer<Player> onClick) {
        return MenuEntry.of(label, icon, onClick);
    }

    /** Short buttons, two next to each other. There is no menu before it. */
    public void show(Player player, Component title, List<Component> text, List<MenuEntry> buttons) {
        show(player, title, text, buttons, null);
    }

    /** @param back shows the menu before; null if there is none */
    public void show(
            Player player,
            Component title,
            List<Component> text,
            List<MenuEntry> buttons,
            @Nullable Consumer<Player> back) {
        show(player, Menu.list(title), title, text, buttons, back);
    }

    /** Wide buttons, one below the other. There is no menu before it. */
    public void list(Player player, Component title, List<Component> text, List<MenuEntry> buttons) {
        list(player, title, text, buttons, null);
    }

    /** Without any buttons only the text and the way out. */
    public void list(
            Player player,
            Component title,
            List<Component> text,
            List<MenuEntry> buttons,
            @Nullable Consumer<Player> back) {
        show(player, Menu.list(title).oneColumn(), title, text, buttons, back);
    }

    private void show(
            Player player,
            Menu.Builder menu,
            Component title,
            List<Component> text,
            List<MenuEntry> buttons,
            @Nullable Consumer<Player> back) {
        if (buttons.isEmpty() && back == null) {
            this.menus.show(player, Menu.page(title, text, List.of(), this.menus.close()));
            return;
        }
        text.forEach(menu::text);
        // A list needs a button. The way back is not the exit of a page: closing that would be a click on it
        if (buttons.isEmpty()) menu.button(this.menus.back(back));
        else if (back != null) menu.back(back);
        this.menus.show(player, menu.buttons(buttons).build());
    }

    /**
     * Asks for something to type. Bedrock makes a list to choose from if there is more than one button next to a field. So
     * there the only button goes back if nothing was typed, and closing the window is a click on it, too.
     *
     * @param back shows what was there before
     */
    public void ask(
            Player player,
            Component title,
            List<Component> text,
            Component label,
            int length,
            Consumer<String> typed,
            Consumer<Player> back) {
        MenuInput input = new MenuInput.Text(INPUT, label, length);
        MenuEntry next = MenuEntry.withAnswers(
                this.messages.text("auction.menu.next"),
                Material.PAPER,
                (clicker, answers) -> answers.text(INPUT)
                        .map(String::strip)
                        .filter(answer -> !answer.isEmpty())
                        .ifPresentOrElse(typed, () -> back.accept(clicker)));
        if (BedrockPlayers.hasBedrockClient(player)) {
            List<Component> all = new ArrayList<>(text);
            all.add(this.messages.text("auction.menu.back-if-empty"));
            this.menus.show(player, Menu.page(title, all, List.of(input), next));
            return;
        }
        Menu.Builder menu =
                Menu.list(title).oneColumn().input(input).button(next).back(back);
        text.forEach(menu::text);
        this.menus.show(player, menu.build());
    }

    /** Like {@link #ask} for a whole number of Space Coins; tells the player if it is none and goes back. */
    public void askForMoney(
            Player player,
            Component title,
            List<Component> text,
            Component label,
            Consumer<Long> typed,
            Consumer<Player> back) {
        Consumer<String> read = answer -> {
            OptionalLong amount = amount(answer);
            if (amount.isPresent()) {
                typed.accept(amount.getAsLong());
                return;
            }
            this.messages.send(player, "auction.bad-price", answer);
            back.accept(player);
        };
        ask(player, title, text, label, MAX_LENGTH, read, back);
    }

    /** What a player typed, also with dots as prices are shown; empty if it is no whole number above 0. */
    public static OptionalLong amount(String text) {
        if (!AMOUNT.matcher(text).matches()) return OptionalLong.empty();
        long amount = Long.parseLong(text.replace(".", ""));
        return amount > 0 ? OptionalLong.of(amount) : OptionalLong.empty();
    }

    /** Goes on with what the database says; tells the player if it is not there. */
    public <T> void load(Player player, CompletableFuture<T> work, Consumer<T> next) {
        work.whenComplete((result, error) -> {
            if (error != null) this.messages.send(player, "common.database-unavailable");
            else this.scheduler.runOn(player, () -> next.accept(result), null);
        });
    }
}
