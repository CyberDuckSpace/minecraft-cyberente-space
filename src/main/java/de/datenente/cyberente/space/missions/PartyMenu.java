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

import de.datenente.cyberente.menu.MenuDialogs;
import de.datenente.cyberente.messages.Messages;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import java.util.List;
import java.util.Optional;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/** What the {@link MissionMenu} has for players in a party: accept a mission for all, after a warning if one ends. */
final class PartyMenu {

    private final MenuDialogs dialogs;
    private final Messages messages;
    private final MissionRules rules;
    private final PartyRuns runs;
    private final PartyDesk party;
    private final MissionDesk desk;

    PartyMenu(
            MenuDialogs dialogs,
            Messages messages,
            MissionRules rules,
            PartyRuns runs,
            PartyDesk party,
            MissionDesk desk) {
        this.dialogs = dialogs;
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
    void choose(Player player, Talk talk, Offer offer, List<DialogBody> body, List<ActionButton> buttons) {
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

    private ActionButton accept(
            String key, Material icon, Talk talk, Offer offer, PartyMode mode, @Nullable PartyRun running) {
        return this.dialogs.button(this.messages.text(key), icon, (clicker, view) -> {
            if (running == null) this.desk.acceptForParty(clicker, offer.mission(), talk, mode, null);
            else confirm(clicker, talk, offer.mission(), mode, running);
        });
    }

    /** A new mission ends the one before for everybody. */
    private void confirm(Player player, Talk talk, Mission mission, PartyMode mode, PartyRun running) {
        String before = this.rules.byId(running.mission()).map(Mission::name).orElse(running.mission());
        List<ActionButton> buttons = List.of(
                this.dialogs.button(
                        this.messages.text("mission.party.replace-now"),
                        Material.RED_DYE,
                        (clicker, view) -> this.desk.acceptForParty(clicker, mission, talk, mode, running.id())),
                this.dialogs.button(
                        this.messages.text("mission.menu.keep"),
                        Material.ARROW,
                        (clicker, view) -> this.desk.visit(clicker, talk)));
        ActionButton close =
                this.dialogs.button(this.messages.text("mission.menu.close"), Material.BARRIER, (clicker, view) -> {});
        this.dialogs.show(
                player,
                this.messages.text("mission.party.replace-title", mission.name()),
                List.of(DialogBody.plainMessage(this.messages.text("mission.party.replace", before))),
                List.of(),
                buttons,
                1,
                close);
    }

    /** What a menu says about an accepted mission besides the rest. */
    Optional<DialogBody> about(Player player, Assignment shown) {
        if (shown.mode() == PartyMode.TOGETHER) return Optional.of(line("mission.party.is-together"));
        if (shown.mode() == PartyMode.ALONE) return Optional.of(line("mission.party.is-alone"));
        return areOwnResting(player) ? Optional.of(line("mission.party.own-rests")) : Optional.empty();
    }

    /** While the party has a mission the player's own ones make no progress. */
    boolean areOwnResting(Player player) {
        return this.runs.assignment(player.getUniqueId()).isPresent();
    }

    private DialogBody line(String key) {
        return DialogBody.plainMessage(this.messages.text(key));
    }
}
