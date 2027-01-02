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
import de.datenente.cyberente.messages.TextClicks;
import de.datenente.cyberente.space.compass.Destination;
import de.datenente.cyberente.space.compass.ShipHint;
import de.datenente.cyberente.space.compass.WayCompass;
import java.util.Collection;
import java.util.List;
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
        long hidden = this.bases.hidden(sender, world -> true);
        if (hidden > 0) this.messages.send(sender, "base.list.undiscovered", hidden);
    }

    /** What a click on a base of the list does. */
    interface Choice {
        /** @param back opens the same list again */
        void of(Player player, OfficialBase base, Consumer<Player> back);
    }

    /** First the bases of the world the player is in, a button leads to all others. On the thread of the player. */
    void open(Player player, @Nullable Consumer<Player> back, Choice choice) {
        List<OfficialBase> here = known(player, true);
        List<OfficialBase> elsewhere = known(player, false);
        if (here.isEmpty() && elsewhere.isEmpty()) {
            this.messages.send(player, "base.list.empty");
            return;
        }
        Consumer<Player> again = clicker -> open(clicker, back, choice);
        if (here.isEmpty()) {
            showElsewhere(player, "base.list.title", elsewhere, back, again, choice);
            return;
        }
        Menu.Builder menu = list(player, "base.list.title", here, true, again, choice);
        if (!elsewhere.isEmpty()) {
            menu.button(MenuEntry.of(
                    this.messages.text("base.list.elsewhere", elsewhere.size()),
                    Material.ENDER_EYE,
                    clicker -> openElsewhere(clicker, again, choice)));
        }
        if (back != null) menu.back(back);
        this.menus.show(player, menu.build());
    }

    /** Asks again: meanwhile he can have changed the world. */
    private void openElsewhere(Player player, Consumer<Player> back, Choice choice) {
        List<OfficialBase> elsewhere = known(player, false);
        Consumer<Player> again = clicker -> openElsewhere(clicker, back, choice);
        if (elsewhere.isEmpty()) back.accept(player);
        else showElsewhere(player, "base.list.elsewhere.title", elsewhere, back, again, choice);
    }

    private void showElsewhere(
            Player player,
            String title,
            List<OfficialBase> bases,
            @Nullable Consumer<Player> back,
            Consumer<Player> again,
            Choice choice) {
        Menu.Builder menu = list(player, title, bases, false, again, choice);
        if (back != null) menu.back(back);
        this.menus.show(player, menu.build());
    }

    /** @param again opens this list once more */
    private Menu.Builder list(
            Player player,
            String title,
            List<OfficialBase> bases,
            boolean isHere,
            Consumer<Player> again,
            Choice choice) {
        Menu.Builder menu = Menu.list(this.messages.text(title)).oneColumn();
        long hidden = this.bases.hidden(player, world -> world.equals(player.getWorld()) == isHere);
        if (hidden > 0) menu.text(this.messages.text("base.list.undiscovered", hidden));
        for (OfficialBase base : bases) {
            menu.button(MenuEntry.of(
                            describe("base.list.button", base),
                            Material.COMPASS,
                            clicker -> choice.of(clicker, base, again))
                    .withChosen(isGoal(player, base)));
        }
        return menu;
    }

    private List<OfficialBase> known(Player player, boolean isHere) {
        return this.bases.known(player).stream()
                .filter(base -> player.getWorld().equals(base.place().getWorld()) == isHere)
                .toList();
    }

    /** With its name, where it is and its coordinates. */
    Component describe(String key, OfficialBase base) {
        return this.messages.text(
                key,
                base.name(),
                this.messages.text(base.whereKey()),
                base.place().getBlockX(),
                base.place().getBlockZ());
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

    /** The same for a hidden base and one that does not exist. */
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
        player.sendMessage(describe("base.elsewhere", base));
        this.travel.byShip().tell(player, base.place().getWorld());
        if (this.travel.byWarp().getAsBoolean()) {
            String command = WARP_COMMAND + base.id();
            this.messages.send(
                    player,
                    "base.way-warp",
                    TextClicks.whole(this.messages.text("base.command", command), ClickEvent.runCommand(command)));
        }
    }
    // endregion
}
