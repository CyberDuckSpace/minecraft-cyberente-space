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

import de.datenente.cyberente.menu.Menu;
import de.datenente.cyberente.menu.MenuEntry;
import de.datenente.cyberente.menu.Menus;
import de.datenente.cyberente.messages.ChatList;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.compass.Destination;
import de.datenente.cyberente.space.compass.ShipHint;
import de.datenente.cyberente.space.compass.WayCompass;
import de.datenente.cyberente.space.missions.Planet;
import java.util.Collection;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/** Lists the {@link KnownBases} and shows the way to them. */
final class BaseGuide {

    /** Blocks to the middle of the base where the compass has done its job. */
    static final double ARRIVAL_DISTANCE = 30;

    /** Behind the name of a base in the command: sets the compass at once. */
    static final String COMPASS = "compass";

    private static final String COMMAND = "/" + BasesCommand.NAME + " ";
    private static final String WARP_COMMAND = "/warp ";

    private final Messages messages;
    private final Menus menus;
    private final KnownBases bases;
    private final WayCompass compass;
    private final Travel travel;

    /** How players get to other planets at the moment. */
    record Travel(ShipHint byShip, BooleanSupplier byWarp) {}

    BaseGuide(Messages messages, Menus menus, KnownBases bases, WayCompass compass, Travel travel) {
        this.messages = messages;
        this.menus = menus;
        this.bases = bases;
        this.compass = compass;
        this.travel = travel;
    }

    // region List
    /** For the console. */
    void tell(CommandSender sender) {
        Collection<OfficialBase> known = this.bases.known(sender);
        if (known.isEmpty()) {
            this.messages.send(sender, "base.list.empty");
            return;
        }
        ChatList list = new ChatList(this.messages);
        sender.sendMessage(list.title(this.messages.text("base.list.title")));
        known.forEach(base -> sender.sendMessage(list.row(describe("base.list.row", base))));
        if (this.bases.hidden() > 0) this.messages.send(sender, "base.list.hidden", this.bases.hidden());
    }

    /**
     * On the thread of the player.
     *
     * @param onClick what a click on a base does
     */
    void open(Player player, @Nullable Consumer<Player> back, BiConsumer<Player, OfficialBase> onClick) {
        Collection<OfficialBase> known = this.bases.known(player);
        if (known.isEmpty()) {
            this.messages.send(player, "base.list.empty");
            return;
        }
        Menu.Builder menu = Menu.list(this.messages.text("base.list.title")).oneColumn();
        if (this.bases.hidden() > 0) menu.text(this.messages.text("base.list.hidden", this.bases.hidden()));
        for (OfficialBase base : known) {
            menu.button(MenuEntry.of(
                            describe("base.list.button", base),
                            Material.COMPASS,
                            clicker -> onClick.accept(clicker, base))
                    .withChosen(isGoal(player, base)));
        }
        if (back != null) menu.back(back);
        this.menus.show(player, menu.build());
    }

    /** With its name, planet and coordinates. */
    Component describe(String key, OfficialBase base) {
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
    /** Whether this is where the player goes. */
    boolean isGoal(Player player, OfficialBase base) {
        return this.compass
                .destination(player)
                .map(Destination::command)
                .filter(command(base)::equals)
                .isPresent();
    }

    /** From now on the player goes there. In another world a spaceship offers the trip, all others read how to get there. On the player's thread. */
    void show(Player player, String id) {
        OfficialBase base = this.bases.find(player, id).orElse(null);
        if (base == null) {
            tellUnknown(player, id);
        } else if (!this.compass.give(player, destination(base))) {
            tellWay(player, base);
        }
    }

    /** The same for a base that nobody has found yet and one that does not exist. */
    void tellUnknown(CommandSender sender, String id) {
        this.messages.send(sender, "base.unknown", id);
    }

    private Destination destination(OfficialBase base) {
        return new Destination(
                base.name(), base.place(), ARRIVAL_DISTANCE, command(base), () -> this.bases.isOpen(base));
    }

    /** Gives the compass once more, without a menu. */
    private static String command(OfficialBase base) {
        return COMMAND + KnownBases.word(base) + " " + COMPASS;
    }

    private void tellWay(Player player, OfficialBase base) {
        player.sendMessage(describe("base.away", base));
        this.travel.byShip().tell(player, base.place().getWorld());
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
