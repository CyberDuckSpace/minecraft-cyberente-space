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
package de.datenente.cyberente.space.auction;

import de.datenente.cyberente.menu.MenuDialogs;
import de.datenente.cyberente.menu.MenuIcon;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import java.util.List;
import java.util.OptionalLong;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.regex.Pattern;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/**
 * What the windows of the auction house and of the pickup orders have in common. Everything on the player's thread. A window
 * can stay open for long, so every click has to ask again what is allowed and still there.
 */
public final class Windows {

    private static final String INPUT = "text";
    private static final int MAX_LENGTH = 13;

    /** Up to 10 digits; dots only between thousands. */
    private static final Pattern AMOUNT = Pattern.compile("\\d{1,10}|\\d{1,3}(\\.\\d{3}){1,3}");

    private final TaskScheduler scheduler;
    private final Messages messages;
    private final MenuDialogs dialogs;

    public Windows(TaskScheduler scheduler, Messages messages) {
        this.scheduler = scheduler;
        this.messages = messages;
        this.dialogs = new MenuDialogs(scheduler, messages);
    }

    public ActionButton button(Component label, Material icon, Consumer<Player> onClick) {
        return button(label, MenuIcon.of(icon), onClick);
    }

    public ActionButton button(Component label, MenuIcon icon, Consumer<Player> onClick) {
        return this.dialogs.button(label, icon, (clicker, view) -> onClick.accept(clicker));
    }

    public ActionButton back(Consumer<Player> to) {
        return button(this.messages.text("menu.back"), Material.ARROW, to);
    }

    public ActionButton close() {
        return button(this.messages.text("menu.close"), Material.BARRIER, clicker -> {});
    }

    /** Short buttons, two next to each other. */
    public void show(
            Player player, Component title, List<Component> text, List<ActionButton> buttons, ActionButton exit) {
        show(player, title, text, buttons, MenuDialogs.COLUMNS, exit);
    }

    /** Wide buttons, one below the other. Without any only the text and the way out. */
    public void list(
            Player player, Component title, List<Component> text, List<ActionButton> buttons, ActionButton exit) {
        show(player, title, text, buttons, 1, exit);
    }

    private void show(
            Player player,
            Component title,
            List<Component> text,
            List<ActionButton> buttons,
            int columns,
            ActionButton exit) {
        List<DialogBody> body =
                text.stream().<DialogBody>map(DialogBody::plainMessage).toList();
        // A menu needs a button
        if (buttons.isEmpty()) this.dialogs.show(player, title, body, List.of(), List.of(exit), columns, close());
        else this.dialogs.show(player, title, body, List.of(), buttons, columns, exit);
    }

    /**
     * Asks for something to type. There is one button only: with more of them Bedrock makes a list to choose from. Closing the
     * window is a click, too; then nothing was typed and nothing happens.
     */
    public void ask(
            Player player, Component title, List<Component> text, Component label, int length, Consumer<String> typed) {
        DialogInput input = DialogInput.text(INPUT, label)
                .width(MenuDialogs.INPUT_WIDTH)
                .maxLength(length)
                .build();
        ActionButton next = this.dialogs.button(this.messages.text("auction.menu.next"), (clicker, view) -> {
            String answer = view == null ? null : view.getText(INPUT);
            if (answer != null && !answer.isBlank()) typed.accept(answer.strip());
        });
        DialogBase base = DialogBase.builder(title)
                .body(text.stream().<DialogBody>map(DialogBody::plainMessage).toList())
                .inputs(List.of(input))
                .build();
        this.dialogs.showDialog(player, base, DialogType.notice(next));
    }

    /** Like {@link #ask} for a whole number of Space Coins; tells the player if it is none. */
    public void askForMoney(
            Player player, Component title, List<Component> text, Component label, Consumer<Long> typed) {
        ask(player, title, text, label, MAX_LENGTH, answer -> {
            OptionalLong amount = amount(answer);
            if (amount.isEmpty()) this.messages.send(player, "auction.bad-price", answer);
            else typed.accept(amount.getAsLong());
        });
    }

    /** What a player typed, also with dots as prices are shown; empty if it is no whole number above 0. */
    static OptionalLong amount(String text) {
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
