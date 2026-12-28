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
package de.datenente.cyberente.space.bases;

import de.datenente.cyberente.menu.MenuDialogs;
import de.datenente.cyberente.messages.ChatList;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.platform.BedrockPlayers;
import de.datenente.cyberente.space.compass.Destination;
import de.datenente.cyberente.space.compass.WayCompass;
import de.datenente.cyberente.space.missions.Planet;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import java.util.stream.Stream;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * Shows the official bases and the way to them. Side bases that nobody has found are only counted: where they stand is for the
 * players to find out.
 */
final class BaseGuide {

    /** Blocks to the middle of the base where the compass has done its job. */
    static final double ARRIVAL_DISTANCE = 30;

    private static final String COMMAND = "/" + BasesCommand.NAME + " ";
    private static final String SHIP_COMMAND = "/vehicle fly ";
    private static final String WARP_COMMAND = "/warp ";

    private final Messages messages;
    private final MenuDialogs menus;
    private final BedrockPlayers bedrockPlayers;
    private final BaseDirectory directory;
    private final WayCompass compass;
    private final Predicate<Planet> enabled;
    private final Travel travel;

    /** How players get to other planets at the moment. */
    record Travel(BooleanSupplier byShip, BooleanSupplier byWarp) {}

    /** @param enabled whether the bases of a planet are shown */
    BaseGuide(
            Messages messages,
            MenuDialogs menus,
            BedrockPlayers bedrockPlayers,
            BaseDirectory directory,
            WayCompass compass,
            Predicate<Planet> enabled,
            Travel travel) {
        this.messages = messages;
        this.menus = menus;
        this.bedrockPlayers = bedrockPlayers;
        this.directory = directory;
        this.compass = compass;
        this.enabled = enabled;
        this.travel = travel;
    }

    // region Known bases
    /** Every id once: the one in the world of the player, if several worlds have it. */
    Collection<OfficialBase> known(CommandSender sender) {
        World here = sender instanceof Player player ? player.getWorld() : null;
        Map<String, OfficialBase> known = new LinkedHashMap<>();
        all().filter(OfficialBase::isFound)
                .sorted(Comparator.comparing(base -> !base.place().getWorld().equals(here)))
                .forEach(base -> known.putIfAbsent(base.id(), base));
        return known.values();
    }

    private Stream<OfficialBase> all() {
        return this.directory.all().stream()
                .filter(base ->
                        Planet.of(base.place().getWorld()).filter(this.enabled).isPresent());
    }

    private long hidden() {
        return all().filter(base -> !base.isFound()).count();
    }

    private Optional<OfficialBase> find(CommandSender sender, String id) {
        String wanted = id.toLowerCase(Locale.ROOT);
        return known(sender).stream().filter(base -> base.id().equals(wanted)).findFirst();
    }
    // endregion

    // region List
    void list(CommandSender sender) {
        Collection<OfficialBase> known = known(sender);
        if (known.isEmpty()) {
            this.messages.send(sender, "base.list.empty");
            return;
        }
        if (sender instanceof Player player && this.bedrockPlayers.isBedrock(player)) {
            menu(player, known);
            return;
        }
        ChatList list = new ChatList(this.messages);
        sender.sendMessage(list.title(this.messages.text("base.list.title")));
        known.forEach(base -> sender.sendMessage(list.row(row(sender, base))));
        if (hidden() > 0) this.messages.send(sender, "base.list.hidden", hidden());
    }

    private Component row(CommandSender sender, OfficialBase base) {
        Component place = describe("base.list.row", base);
        if (!(sender instanceof Player player)) return place;
        Component button = isHere(player, base)
                ? button("base.list.compass", "base.list.compass-hover", base)
                : button("base.list.way", "base.list.way-hover", base);
        return place.appendSpace().append(button);
    }

    private Component button(String key, String hoverKey, OfficialBase base) {
        String command = COMMAND + base.id();
        return this.messages
                .text(key)
                .hoverEvent(HoverEvent.showText(this.messages.text(hoverKey, command)))
                .clickEvent(ClickEvent.runCommand(command));
    }

    /** Bedrock has no clicks in the chat. */
    private void menu(Player player, Collection<OfficialBase> known) {
        List<ActionButton> buttons = known.stream()
                .map(base -> this.menus.button(
                        describe("base.list.button", base), (clicker, view) -> show(clicker, base.id())))
                .toList();
        List<DialogBody> hint = hidden() == 0
                ? List.of()
                : List.of(DialogBody.plainMessage(this.messages.text("base.list.hidden", hidden())));
        this.menus.show(player, this.messages.text("base.list.title"), hint, List.of(), buttons, 1, null);
    }

    /** With its name, planet and coordinates. */
    private Component describe(String key, OfficialBase base) {
        return this.messages.text(
                key,
                base.name(),
                planet(base),
                base.place().getBlockX(),
                base.place().getBlockZ());
    }

    private Component planet(OfficialBase base) {
        return this.messages.text(
                Planet.of(base.place().getWorld()).orElseThrow().nameKey());
    }
    // endregion

    // region Way
    /** A compass in the same world, otherwise how to get to the other one. On the player's thread. */
    void show(Player player, String id) {
        OfficialBase base = find(player, id).orElse(null);
        if (base == null) {
            // Says nothing about bases that nobody has found yet
            this.messages.send(player, "base.unknown", id);
        } else if (isHere(player, base)) {
            this.compass.give(player, destination(base));
        } else {
            tellWay(player, base);
        }
    }

    private Destination destination(OfficialBase base) {
        return new Destination(
                base.name(),
                base.place(),
                ARRIVAL_DISTANCE,
                COMMAND + base.id(),
                () -> Planet.of(base.place().getWorld()).filter(this.enabled).isPresent());
    }

    private static boolean isHere(Player player, OfficialBase base) {
        return player.getWorld().equals(base.place().getWorld());
    }

    private void tellWay(Player player, OfficialBase base) {
        player.sendMessage(describe("base.away", base));
        if (this.travel.byShip().getAsBoolean()) {
            String planet =
                    Planet.of(base.place().getWorld()).orElseThrow().name().toLowerCase(Locale.ROOT);
            this.messages.send(player, "base.way-ship", SHIP_COMMAND + planet, COMMAND + base.id());
        }
        if (this.travel.byWarp().getAsBoolean()) {
            String command = WARP_COMMAND + base.id();
            this.messages.send(
                    player,
                    "base.way-warp",
                    this.messages.text("base.command", command).clickEvent(ClickEvent.runCommand(command)));
        }
    }
    // endregion
}
