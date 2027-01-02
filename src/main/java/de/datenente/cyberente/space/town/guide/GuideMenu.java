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
package de.datenente.cyberente.space.town.guide;

import de.datenente.cyberente.menu.Menu;
import de.datenente.cyberente.menu.MenuEntry;
import de.datenente.cyberente.menu.Menus;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.preferences.Setting;
import de.datenente.cyberente.preferences.SettingStore;
import de.datenente.cyberente.space.npc.NpcViewers;
import de.datenente.cyberente.space.tour.TourQuestions;
import de.datenente.cyberente.space.town.residents.DuckSpeech;
import de.datenente.cyberente.space.town.residents.Townsfolk;
import de.datenente.cyberente.space.town.times.PondTimes;
import java.util.function.Consumer;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/** What Fridolin offers: the tour, and that he leaves somebody alone. On the thread of the player. */
final class GuideMenu {

    /** Saved for all servers, never changes. */
    static final Setting<Boolean> GREETS = Setting.flag("town-guide", true);

    private final Menus menus;
    private final Messages messages;
    private final SettingStore settings;
    private final NpcViewers viewers;
    private final DuckSpeech speech;
    private final TourGuide tours;
    private final TourQuestions<TourStop> questions;
    private final PondTimes times;

    GuideMenu(
            Menus menus,
            Messages messages,
            SettingStore settings,
            NpcViewers viewers,
            DuckSpeech speech,
            TourGuide tours,
            PondTimes times) {
        this.menus = menus;
        this.messages = messages;
        this.settings = settings;
        this.viewers = viewers;
        this.speech = speech;
        this.tours = tours;
        this.questions = new TourQuestions<>(
                menus, messages, viewers.bedrock(), () -> speech.name(Townsfolk.FRIDOLIN), tours, tours.memory());
        tours.onClick(this.questions::clicked, this.questions::hit);
        this.times = times;
    }

    /** Somebody comes into the town. */
    void greet(Player player) {
        if (!GREETS.of(player)) return;
        this.speech.say(player, Townsfolk.FRIDOLIN, this.messages.text("town.guide.greeting", player.getName()));
        // Bedrock has nothing to click in the chat
        boolean isBedrock = this.viewers.bedrock().test(player);
        this.messages.send(player, isBedrock ? "town.guide.invite.bedrock" : "town.guide.invite.java");
    }

    /** A click on him. */
    void open(Player player) {
        open(player, null);
    }

    void open(Player player, @Nullable Consumer<Player> back) {
        boolean greets = GREETS.of(player);
        Menu.Builder menu = Menu.list(this.speech.name(Townsfolk.FRIDOLIN))
                .text(this.messages.text("town.guide.menu.text"))
                .button(tour(player))
                .button(MenuEntry.of(
                        this.messages.text("town.times.menu"),
                        Material.GOLD_BLOCK,
                        clicker -> openTimes(clicker, back)))
                .button(MenuEntry.of(
                                this.messages.text(greets ? "town.guide.menu.greets" : "town.guide.menu.silent"),
                                Material.BELL,
                                clicker -> choose(clicker, !greets))
                        .withHint(this.messages.text("town.guide.menu.greets-hint")))
                .oneColumn();
        if (back != null) menu.back(back);
        this.menus.show(player, menu.build());
    }

    /** Starts the tour, or ends the one he is on. */
    MenuEntry tour(Player player) {
        return this.tours.isGuiding(player)
                ? MenuEntry.of(this.messages.text("town.guide.menu.stop"), Material.BARRIER, this.questions::askToStop)
                : MenuEntry.of(this.messages.text("town.guide.menu.start"), Material.FEATHER, this::startTour);
    }

    /** The first tour begins at once, later ones where the player wants. */
    void startTour(Player player) {
        if (this.tours.isGuiding(player)) return;
        if (this.tours.memory().knowsTour(player) && this.tours.isInTown(player)) {
            this.questions.chooseStop(player, this.tours.memory().stops());
        } else {
            this.tours.start(player, null);
        }
    }

    private void openTimes(Player player, @Nullable Consumer<Player> back) {
        this.times.refreshFor(player, () -> showTimes(player, back));
    }

    private void showTimes(Player player, @Nullable Consumer<Player> back) {
        this.menus.show(
                player,
                Menu.list(this.messages.text("town.times.menu"))
                        .text(this.times.text())
                        .back(clicker -> open(clicker, back))
                        // A list needs a button
                        .button(MenuEntry.of(
                                this.messages.text("town.times.refresh"),
                                Material.CLOCK,
                                clicker -> openTimes(clicker, back)))
                        .build());
    }

    void choose(Player player, boolean greets) {
        this.settings.choose(player, GREETS, greets);
        this.messages.send(player, greets ? "town.guide.on" : "town.guide.off");
    }
}
