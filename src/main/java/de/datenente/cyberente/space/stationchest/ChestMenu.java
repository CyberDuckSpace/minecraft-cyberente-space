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
package de.datenente.cyberente.space.stationchest;

import de.datenente.cyberente.menu.Menu;
import de.datenente.cyberente.menu.MenuEntry;
import de.datenente.cyberente.menu.MenuPlace;
import de.datenente.cyberente.menu.Menus;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.menus.Windows;
import de.datenente.cyberente.space.npc.NpcMarker;
import de.datenente.cyberente.space.npc.PackPictures;
import de.datenente.cyberente.space.storage.StationBase;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/**
 * What stands before the chest of a station: its pages, and who has put in and taken what. All on
 * the player's thread; every click asks again whether the player still stands there.
 */
final class ChestMenu {

    /** Sees who has put in and taken what. */
    static final String HISTORY_PERMISSION = "cyberente.storage.history";

    private static final DateTimeFormatter TIME =
            DateTimeFormatter.ofPattern("dd.MM. HH:mm").withZone(ZoneId.systemDefault());

    private final Messages messages;
    private final Menus menus;
    private final Windows windows;
    private final ChestDatabase database;
    private final ChestDesk desk;
    private final PackPictures pictures;

    ChestMenu(
            Messages messages,
            Menus menus,
            Windows windows,
            ChestDatabase database,
            ChestDesk desk,
            PackPictures pictures) {
        this.messages = messages;
        this.menus = menus;
        this.windows = windows;
        this.database = database;
        this.desk = desk;
        this.pictures = pictures;
    }

    /** At which chest the player stands. */
    private record Visit(Player player, StationBase base, Location place) {}

    void open(Player player, StationBase base, Location place) {
        show(new Visit(player, base, place));
    }

    private boolean isAtChest(Visit visit) {
        if (this.desk.canReach(visit.player(), visit.place())) return true;
        this.messages.send(visit.player(), "storage.too-far");
        return false;
    }

    /** The one that floats over the chest. */
    private Component withSymbol(Player player, Component text) {
        return this.pictures.text(player, NpcMarker.STATION_CHEST.picture(Material.TRAPPED_CHEST), text);
    }

    private Component title(Visit visit) {
        return this.messages.text("station-chest.title", visit.base().name());
    }

    // region Pages
    private void show(Visit visit) {
        if (!isAtChest(visit)) return;
        this.windows.load(visit.player(), this.database.look(visit.base().id()), chest -> show(visit, chest));
    }

    private void show(Visit visit, StationChest chest) {
        List<MenuEntry> buttons = new ArrayList<>();
        chest.pages()
                .forEach((number, page) -> buttons.add(MenuEntry.of(
                        this.messages.text("storage.menu.page", number, page.used(), page.slots()),
                        Material.TRAPPED_CHEST,
                        clicker -> enter(visit, number))));
        if (maySeeHistory(visit)) {
            buttons.add(MenuEntry.of(
                    this.messages.text("station-chest.history"),
                    Material.WRITABLE_BOOK,
                    clicker -> loadHistory(visit)));
        }
        this.windows.show(
                visit.player(),
                title(visit),
                List.of(withSymbol(visit.player(), this.messages.text("station-chest.intro"))),
                buttons);
    }

    private void enter(Visit visit, int number) {
        if (!isAtChest(visit)) return;
        this.desk.open(
                visit.player(),
                new PageKey(visit.base().id(), number),
                withSymbol(
                        visit.player(),
                        this.messages.text(
                                "storage.menu.page-title", visit.base().name(), number)),
                visit.place());
    }
    // endregion

    // region History
    private static boolean maySeeHistory(Visit visit) {
        return visit.player().hasPermission(HISTORY_PERMISSION);
    }

    private void loadHistory(Visit visit) {
        // The window may be older than the permission
        if (!maySeeHistory(visit) || !isAtChest(visit)) return;
        this.windows.load(visit.player(), this.database.history(visit.base().id()), entries -> {
            if (entries.isEmpty()) {
                List<Component> text = List.of(this.messages.text("station-chest.history-empty"));
                this.windows.list(visit.player(), title(visit), text, List.of(), clicker -> show(visit));
            } else {
                showHistory(visit, entries, new MenuPlace());
            }
        });
    }

    private void showHistory(Visit visit, List<HistoryEntry> entries, MenuPlace place) {
        Menu.Builder menu = Menu.list(this.messages.text("station-chest.history"))
                .oneColumn()
                .searchable()
                .staysOpen()
                .place(place)
                .back(clicker -> show(visit));
        for (HistoryEntry entry : entries) {
            Component label = this.messages.text(
                    entry.isTaken() ? "station-chest.history-taken" : "station-chest.history-put",
                    TIME.format(entry.time()),
                    entry.player(),
                    entry.amount(),
                    entry.item());
            menu.button(MenuEntry.of(label, entry.type(), clicker -> showHistory(visit, entries, place)));
        }
        this.menus.show(visit.player(), menu.build());
    }
    // endregion
}
