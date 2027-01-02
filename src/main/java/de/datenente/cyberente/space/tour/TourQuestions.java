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
package de.datenente.cyberente.space.tour;

import de.datenente.cyberente.menu.Menu;
import de.datenente.cyberente.menu.MenuEntry;
import de.datenente.cyberente.menu.Menus;
import de.datenente.cyberente.messages.Messages;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/**
 * What a guide asks: where a tour begins, and before a stop is skipped or the tour broken off. A right click on him skips, a hit
 * stops. On the thread of the player.
 *
 * @param <S> the stops of the tour
 */
public final class TourQuestions<S extends TourStep> {

    private final Menus menus;
    private final Messages messages;
    private final Predicate<Player> isBedrock;
    private final Supplier<Component> guide;
    private final String stopKey;
    private final Tours<S> tours;
    private final TourMemory<S> memory;

    /**
     * @param guide his name
     * @param stopKey key of a message: the button that ends the tour
     */
    public TourQuestions(
            Menus menus,
            Messages messages,
            Predicate<Player> isBedrock,
            Supplier<Component> guide,
            String stopKey,
            Tours<S> tours,
            TourMemory<S> memory) {
        this.menus = menus;
        this.messages = messages;
        this.isBedrock = isBedrock;
        this.guide = guide;
        this.stopKey = stopKey;
        this.tours = tours;
        this.memory = memory;
    }

    // region Clicks on the guide
    /** On Bedrock a tap is a hit: there both are offered at once. */
    public void clicked(Player player) {
        if (this.isBedrock.test(player)) askWhatNow(player);
        else askToSkip(player);
    }

    public void hit(Player player) {
        if (this.isBedrock.test(player)) askWhatNow(player);
        else askToStop(player);
    }
    // endregion

    // region Where it begins
    /** @param stops those there are at the moment */
    public void chooseStop(Player player, List<S> stops) {
        Menu.Builder menu = Menu.list(this.messages.text("town.guide.from.title"));
        this.memory
                .next(player)
                .ifPresent(next -> menu.button(MenuEntry.of(
                        this.messages.text("town.guide.from.next", name(next)), Material.LIME_DYE, startAt(next))));
        menu.button(MenuEntry.of(this.messages.text("town.guide.from.start"), Material.FEATHER, startAt(null)));
        for (S stop : stops) menu.button(MenuEntry.of(name(stop), Material.MAP, startAt(stop)));
        this.menus.show(player, menu.oneColumn().build());
    }

    private Consumer<Player> startAt(@Nullable S first) {
        return clicker -> this.tours.start(clicker, first);
    }

    private Component name(S stop) {
        return this.messages.text(stop.nameKey());
    }
    // endregion

    // region Before the end
    /** Before the tour is broken off. */
    public void askToStop(Player player) {
        if (!this.tours.isGuiding(player)) return;
        List<Component> body = this.memory
                .next(player)
                .map(next -> List.of(this.messages.text("town.guide.ask.text", name(next))))
                .orElse(List.of());
        MenuEntry yes = MenuEntry.of(this.messages.text("town.guide.ask.yes"), Material.BARRIER, this.tours::stop);
        this.menus.show(player, Menu.question(this.messages.text("town.guide.ask.title"), body, yes, goOn()));
    }

    /** Before a stop is left out. */
    private void askToSkip(Player player) {
        S stop = this.memory.next(player).orElse(null);
        if (!this.tours.isGuiding(player) || stop == null) return;
        MenuEntry yes = MenuEntry.of(
                this.messages.text("town.guide.skip.yes"), Material.ARROW, clicker -> this.tours.skip(clicker, stop));
        this.menus.show(
                player, Menu.question(this.messages.text("town.guide.skip.title", name(stop)), List.of(), yes, goOn()));
    }

    /** Skipping or stopping; the click on one of them is followed by its question. */
    public void askWhatNow(Player player) {
        if (!this.tours.isGuiding(player)) return;
        this.menus.show(
                player,
                Menu.list(this.guide.get())
                        .button(goOn())
                        .button(MenuEntry.of(
                                this.messages.text("town.guide.menu.skip"), Material.ARROW, this::askToSkip))
                        .button(MenuEntry.of(this.messages.text(this.stopKey), Material.BARRIER, this::askToStop))
                        .oneColumn()
                        .build());
    }

    private MenuEntry goOn() {
        return MenuEntry.of(this.messages.text("town.guide.ask.no"), Material.FEATHER, clicker -> {});
    }
    // endregion
}
