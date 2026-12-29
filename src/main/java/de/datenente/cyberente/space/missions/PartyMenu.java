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
package de.datenente.cyberente.space.missions;

import de.datenente.cyberente.menu.Menu;
import de.datenente.cyberente.menu.MenuEntry;
import de.datenente.cyberente.menu.Menus;
import de.datenente.cyberente.messages.Messages;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/** What the {@link MissionMenu} has for players in a party: accept a mission for all, after a warning if one ends. */
final class PartyMenu {

    private final Menus menus;
    private final Messages messages;
    private final MissionRules rules;
    private final PartyRuns runs;
    private final PartyDesk party;
    private final MissionDesk desk;

    PartyMenu(Menus menus, Messages messages, MissionRules rules, PartyRuns runs, PartyDesk party, MissionDesk desk) {
        this.menus = menus;
        this.messages = messages;
        this.rules = rules;
        this.runs = runs;
        this.party = party;
        this.desk = desk;
    }

    /** Whether what the player accepts is for the whole party. */
    boolean isFor(Player player) {
        return this.runs.acceptingFor(player.getUniqueId()).isPresent();
    }

    boolean mayDecide(Player player) {
        return this.party.mayDecide(player);
    }

    /** How to do it: together or everybody for themselves. */
    void choose(Player player, Talk talk, Offer offer, List<Component> body, List<MenuEntry> buttons) {
        if (!mayDecide(player)) {
            body.add(line("mission.party.not-allowed"));
            return;
        }
        PartyRun running = this.runs.runOf(player.getUniqueId()).orElse(null);
        body.add(line("mission.party.about-together"));
        body.add(line("mission.party.about-alone"));
        buttons.add(
                accept("mission.party.accept-together", Material.LIME_DYE, talk, offer, PartyMode.TOGETHER, running));
        buttons.add(accept("mission.party.accept-alone", Material.ORANGE_DYE, talk, offer, PartyMode.ALONE, running));
    }

    boolean mayShare(Player player) {
        return this.party.mayShare(player);
    }

    /**
     * Asks how to share an own mission with the party.
     *
     * @param back to where the player was
     */
    void share(Player player, Assignment own, Consumer<Player> back) {
        if (this.party.refuseSharing(player)) return;
        PartyRun running = this.runs.runOf(player.getUniqueId()).orElse(null);
        int goal = own.progress().stage(own.mission()).goal();
        this.menus.show(
                player,
                Menu.list(shareTitle(own))
                        .text(this.messages.text(
                                "mission.party.share-kept", own.progress().delivered(), goal))
                        .text(line("mission.party.about-together"))
                        .text(line("mission.party.about-alone"))
                        .buttons(List.of(
                                share(
                                        "mission.party.share-together",
                                        Material.LIME_DYE,
                                        own,
                                        PartyMode.TOGETHER,
                                        running,
                                        back),
                                share(
                                        "mission.party.share-alone",
                                        Material.ORANGE_DYE,
                                        own,
                                        PartyMode.ALONE,
                                        running,
                                        back)))
                        .oneColumn()
                        .back(back)
                        .build());
    }

    private Component shareTitle(Assignment own) {
        return this.messages.text("mission.party.share-title", own.mission().name());
    }

    private MenuEntry share(
            String key,
            Material icon,
            Assignment own,
            PartyMode mode,
            @Nullable PartyRun running,
            Consumer<Player> back) {
        return MenuEntry.of(this.messages.text(key), icon, clicker -> {
            if (running == null) this.desk.overview().share(clicker, own, mode, null);
            else
                replace(
                        clicker,
                        shareTitle(own),
                        running,
                        sure -> this.desk.overview().share(sure, own, mode, running.id()),
                        back);
        });
    }

    private MenuEntry accept(
            String key, Material icon, Talk talk, Offer offer, PartyMode mode, @Nullable PartyRun running) {
        return MenuEntry.of(this.messages.text(key), icon, clicker -> {
            if (running == null) this.desk.acceptForParty(clicker, offer.mission(), talk, mode, null);
            else confirm(clicker, talk, offer.mission(), mode, running);
        });
    }

    /** A new mission ends the one before for everybody. */
    private void confirm(Player player, Talk talk, Mission mission, PartyMode mode, PartyRun running) {
        replace(
                player,
                this.messages.text("mission.party.replace-title", mission.name()),
                running,
                clicker -> this.desk.acceptForParty(clicker, mission, talk, mode, running.id()),
                clicker -> this.desk.visit(clicker, talk));
    }

    private void replace(
            Player player, Component title, PartyRun running, Consumer<Player> onYes, Consumer<Player> onNo) {
        String before = this.rules.byId(running.mission()).map(Mission::name).orElse(running.mission());
        MenuEntry yes = MenuEntry.of(this.messages.text("mission.party.replace-now"), Material.RED_DYE, onYes);
        MenuEntry no = MenuEntry.of(this.messages.text("mission.menu.keep"), Material.ARROW, onNo);
        this.menus.show(
                player, Menu.question(title, List.of(this.messages.text("mission.party.replace", before)), yes, no));
    }

    /** What a menu says about an accepted mission besides the rest. */
    Optional<Component> about(Player player, Assignment shown) {
        if (shown.mode() == PartyMode.TOGETHER) return Optional.of(line("mission.party.is-together"));
        if (shown.mode() == PartyMode.ALONE) return Optional.of(line("mission.party.is-alone"));
        return areOwnResting(player) ? Optional.of(line("mission.party.own-rests")) : Optional.empty();
    }

    /** While the party has a mission the player's own ones make no progress. */
    boolean areOwnResting(Player player) {
        return this.runs.assignment(player.getUniqueId()).isPresent();
    }

    private Component line(String key) {
        return this.messages.text(key);
    }
}
