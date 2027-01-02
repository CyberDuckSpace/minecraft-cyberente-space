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
package de.datenente.cyberente.space.storage;

import de.datenente.cyberente.menu.MenuEntry;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.menus.Windows;
import de.datenente.cyberente.space.npc.NpcMarker;
import de.datenente.cyberente.space.npc.PackPictures;
import de.datenente.cyberente.space.storage.Growth.Step;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/**
 * Lets the player choose a station and a page. All on the player's thread. Menus can stay open for long, so every click asks
 * again whether the player still stands at the chest and what they have.
 */
final class StorageMenu {

    private final TaskScheduler scheduler;
    private final Messages messages;
    private final Windows windows;
    private final StorageDatabase database;
    private final StationBases bases;
    private final StorageTill till;
    private final StorageDesk desk;
    private final PackPictures pictures;

    /** Players for whom a menu is being loaded. */
    private final Map<UUID, Object> loading = new ConcurrentHashMap<>();

    StorageMenu(
            TaskScheduler scheduler,
            Messages messages,
            Windows windows,
            StorageDatabase database,
            StationBases bases,
            StorageTill till,
            StorageDesk desk,
            PackPictures pictures) {
        this.scheduler = scheduler;
        this.messages = messages;
        this.windows = windows;
        this.database = database;
        this.bases = bases;
        this.till = till;
        this.desk = desk;
        this.pictures = pictures;
    }

    /**
     * At which chest the player stands.
     *
     * @param isForAll whether it opens every station
     */
    private record Visit(Player player, Location place, boolean isForAll) {}

    /** A chest: only this station. */
    void open(Player player, StationBase base, Location place) {
        Visit visit = new Visit(player, place, false);
        load(visit, shelves -> {
            Shelf shelf = shelf(shelves, base);
            boolean isOnlyOne =
                    shelf.pages().size() == 1 && this.till.next(shelf).isEmpty();
            if (isOnlyOne) enter(visit, base, Compartment.FIRST);
            else showPages(visit, base, shelf, null);
        });
    }

    /** An ender chest: all stations. */
    void openAll(Player player, Location place) {
        Visit visit = new Visit(player, place, true);
        load(visit, shelves -> showStations(visit, shelves));
    }

    /** The one that floats over the chest. */
    private Component withSymbol(Player player, Component text) {
        return this.pictures.text(player, NpcMarker.STORAGE.picture(Material.CHEST), text);
    }

    private static Shelf shelf(Map<String, Shelf> shelves, StationBase base) {
        return shelves.getOrDefault(base.id(), Shelf.EMPTY);
    }

    private boolean isAtChest(Visit visit) {
        if (this.desk.canReach(visit.player(), visit.place())) return true;
        this.messages.send(visit.player(), "storage.too-far");
        return false;
    }

    /** Only at the chest; {@code next} gets what the player has now. */
    private void load(Visit visit, Consumer<Map<String, Shelf>> next) {
        Player player = visit.player();
        UUID uuid = player.getUniqueId();
        if (!isAtChest(visit)) return;
        if (!this.database.isAvailable()) {
            this.messages.send(player, "common.database-unavailable");
            return;
        }
        Object request = new Object();
        // Clicked twice
        if (this.loading.putIfAbsent(uuid, request) != null) return;
        this.scheduler.runOnLater(
                player,
                () -> {
                    if (this.loading.remove(uuid, request)) {
                        this.messages.send(player, "common.database-unavailable");
                    }
                },
                () -> this.loading.remove(uuid, request),
                StorageDesk.PATIENCE_TICKS);
        this.database.overview(uuid).whenComplete((shelves, error) -> {
            // It has taken too long, the player knows already
            if (!this.loading.remove(uuid, request)) return;
            if (error != null) this.messages.send(player, "common.database-unavailable");
            else this.scheduler.runOn(player, () -> next.accept(shelves), null);
        });
    }

    // region Stations
    private void showStations(Visit visit, Map<String, Shelf> shelves) {
        List<MenuEntry> buttons = stations(visit.player(), shelves).stream()
                .map(base -> {
                    Shelf shelf = shelf(shelves, base);
                    return MenuEntry.of(
                            this.messages.text("storage.menu.station", base.name(), shelf.used(), shelf.slots()),
                            Material.ENDER_CHEST,
                            clicker -> show(visit, base, null));
                })
                .toList();
        this.windows.show(
                visit.player(),
                this.messages.text("storage.menu.stations"),
                List.of(withSymbol(visit.player(), this.messages.text("storage.menu.which-station"))),
                buttons);
    }

    /** Those of this server, and others in which the player has something. */
    private List<StationBase> stations(Player player, Map<String, Shelf> shelves) {
        List<StationBase> stations = new ArrayList<>(this.bases.all(player));
        List<String> known = stations.stream().map(StationBase::id).toList();
        shelves.keySet().stream()
                .filter(id -> !known.contains(id))
                .sorted()
                .map(this.bases::missing)
                .forEach(stations::add);
        return stations;
    }
    // endregion

    // region Pages
    /** @param result of buying more, on top */
    private void showPages(Visit visit, StationBase base, Shelf shelf, @Nullable Component result) {
        List<MenuEntry> buttons = new ArrayList<>();
        shelf.pages()
                .forEach((number, page) -> buttons.add(MenuEntry.of(
                        this.messages.text("storage.menu.page", number, page.used(), page.slots()),
                        Material.CHEST,
                        clicker -> enter(visit, base, number))));
        this.till
                .next(shelf)
                .ifPresent(step -> this.till.price(step).ifPresent(price -> {
                    Component label = step.isNewPage()
                            ? this.messages.text("storage.grow.page", step.page(), price)
                            : this.messages.text("storage.grow.row", Growth.ROW, price);
                    buttons.add(MenuEntry.of(label, Material.GOLD_INGOT, clicker -> confirm(visit, base, step, price)));
                }));
        List<Component> text = new ArrayList<>();
        if (result != null) text.add(result);
        text.add(withSymbol(visit.player(), this.messages.text("storage.menu.own")));
        if (shelf.isDelivered()) text.add(this.messages.text("storage.menu.arrived"));
        Consumer<Player> back =
                visit.isForAll() ? clicker -> load(visit, shelves -> showStations(visit, shelves)) : null;
        this.windows.show(visit.player(), this.messages.text("storage.menu.title", base.name()), text, buttons, back);
    }

    private void enter(Visit visit, StationBase base, int number) {
        if (!isAtChest(visit)) return;
        Player player = visit.player();
        this.desk.open(
                player,
                StorageVisit.chest(
                        new Compartment(player.getUniqueId(), base.id(), number),
                        withSymbol(player, this.messages.text("storage.menu.page-title", base.name(), number)),
                        visit.place()));
    }

    private void confirm(Visit visit, StationBase base, Step step, Component price) {
        this.windows.show(
                visit.player(),
                this.messages.text("storage.menu.title", base.name()),
                List.of(this.messages.text("storage.grow.question", step.page(), step.slots(), price)),
                List.of(MenuEntry.of(
                        this.messages.text("storage.menu.buy-now", price),
                        Material.GOLD_INGOT,
                        clicker -> buy(visit, base, step))),
                clicker -> show(visit, base, null));
    }

    private void buy(Visit visit, StationBase base, Step step) {
        if (!isAtChest(visit)) return;
        Player player = visit.player();
        this.till.buy(player, base.id(), step, result -> {
            // Also in the chat, where it stays
            player.sendMessage(this.messages.shownTo(player, result));
            if (this.desk.canReach(player, visit.place())) show(visit, base, result);
        });
    }

    private void show(Visit visit, StationBase base, @Nullable Component result) {
        load(visit, shelves -> showPages(visit, base, shelf(shelves, base), result));
    }
    // endregion
}
