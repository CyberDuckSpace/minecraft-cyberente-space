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
package de.datenente.cyberente.space.texts;

import de.datenente.cyberente.menu.Menu;
import de.datenente.cyberente.menu.MenuAnswers;
import de.datenente.cyberente.menu.MenuEntry;
import de.datenente.cyberente.menu.MenuInput;
import de.datenente.cyberente.menu.Menus;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import org.bukkit.Material;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Player;

/** Lets the owner of a floating text change it or take it down. Everything starts on the thread of the player. */
final class TextMenu {

    /** Who may change and take down those of others. */
    static final String OTHERS = "cyberente.floating-text.others";

    private static final String TEXT = "text";
    private static final String COLOR = "color";
    private static final String SIZE = "size";

    private final TaskScheduler scheduler;
    private final Messages messages;
    private final Menus menus;
    private final FloatingTexts texts;

    TextMenu(TaskScheduler scheduler, Messages messages, Menus menus, FloatingTexts texts) {
        this.scheduler = scheduler;
        this.messages = messages;
        this.menus = menus;
        this.texts = texts;
    }

    static boolean mayChange(Player player, TextData data) {
        return data.owner().equals(player.getUniqueId()) || player.hasPermission(OTHERS);
    }

    void open(Player player, Interaction target, TextData data) {
        Menu.Builder menu = Menu.list(this.messages.text("floating-text.title"));
        if (!data.owner().equals(player.getUniqueId())) {
            menu.text(this.messages.text("floating-text.owner", data.ownerName()));
        }
        this.menus.show(
                player,
                menu.button(MenuEntry.of(
                                this.messages.text("floating-text.change"),
                                Material.WRITABLE_BOOK,
                                clicker -> edit(clicker, target, data)))
                        .button(MenuEntry.of(
                                this.messages.text("floating-text.take"),
                                Material.SHEARS,
                                clicker -> take(clicker, target)))
                        .build());
    }

    /** With one button only: closing the window saves what was there before. */
    void edit(Player player, Interaction target, TextData data) {
        List<MenuInput.Option> colors = Arrays.stream(TextColor.values())
                .map(color -> new MenuInput.Option(color.id(), this.messages.text(color.nameKey())))
                .toList();
        List<MenuInput.Option> sizes = Arrays.stream(TextSize.values())
                .map(size -> new MenuInput.Option(size.id(), this.messages.text(size.nameKey())))
                .toList();
        this.menus.show(
                player,
                Menu.page(
                        this.messages.text("floating-text.title"),
                        List.of(this.messages.text("floating-text.hint")),
                        List.of(
                                new MenuInput.Text(
                                        TEXT,
                                        this.messages.text("floating-text.text"),
                                        data.text(),
                                        TextData.MAX_LENGTH),
                                new MenuInput.Choice(
                                        COLOR,
                                        this.messages.text("floating-text.color"),
                                        colors,
                                        data.color().id()),
                                new MenuInput.Choice(
                                        SIZE,
                                        this.messages.text("floating-text.size"),
                                        sizes,
                                        data.size().id())),
                        MenuEntry.withAnswers(
                                this.messages.text("floating-text.save"),
                                Material.OAK_SIGN,
                                (clicker, answers) -> save(clicker, target, answers))));
    }

    private void save(Player player, Interaction target, MenuAnswers answers) {
        String typed = answers.text(TEXT).orElse(null);
        if (typed == null) return;
        onText(player, target, data -> {
            TextData changed = data.with(
                    typed,
                    answers.text(COLOR).map(TextColor::of).orElse(data.color()),
                    answers.text(SIZE).map(TextSize::of).orElse(data.size()));
            if (changed.isEmpty()) this.messages.send(player, "floating-text.empty");
            else this.texts.change(target, changed);
        });
    }

    private void take(Player player, Interaction target) {
        onText(player, target, data -> {
            target.remove();
            this.scheduler.runOn(
                    player,
                    () -> player.getInventory()
                            .addItem(TextItem.create(this.messages))
                            .values()
                            .forEach(left -> player.getWorld().dropItem(player.getLocation(), left)),
                    null);
        });
    }

    /** On the region of the text, if it is still there. The window may have been open for long. */
    private void onText(Player player, Interaction target, Consumer<TextData> action) {
        Runnable gone = () -> this.messages.send(player, "floating-text.gone");
        this.scheduler.runOn(
                target,
                () -> {
                    TextData data = target.isValid() ? TextData.read(target).orElse(null) : null;
                    if (data == null) gone.run();
                    else if (mayChange(player, data)) action.accept(data);
                },
                gone);
    }
}
