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

import de.datenente.cyberente.menu.MenuDialogs;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/**
 * Lets the player choose a station and a compartment. All on the player's thread. Windows can stay open for long, so every
 * click asks again whether the player still stands at the chest and what they have.
 */
final class StorageMenu {

    private final TaskScheduler scheduler;
    private final Messages messages;
    private final MenuDialogs dialogs;
    private final StorageDatabase database;
    private final StationBases bases;
    private final StorageTill till;
    private final StorageDesk desk;

    /** Players for whom a window is being loaded. */
    private final Map<UUID, Object> loading = new ConcurrentHashMap<>();

    StorageMenu(
            TaskScheduler scheduler,
            Messages messages,
            StorageDatabase database,
            StationBases bases,
            StorageTill till,
            StorageDesk desk) {
        this.scheduler = scheduler;
        this.messages = messages;
        this.dialogs = new MenuDialogs(scheduler, messages);
        this.database = database;
        this.bases = bases;
        this.till = till;
        this.desk = desk;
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
            Shelf shelf = shelves.getOrDefault(base.id(), Shelf.EMPTY);
            boolean isOnlyOne =
                    shelf.stacks().size() == 1 && this.till.price(shelf.next()).isEmpty();
            if (isOnlyOne) enter(visit, base, Compartment.FIRST);
            else showCompartments(visit, base, shelf, null);
        });
    }

    /** An ender chest: all stations. */
    void openAll(Player player, Location place) {
        Visit visit = new Visit(player, place, true);
        load(visit, shelves -> showStations(visit, shelves));
    }

    /** Only at the chest; {@code next} gets what the player has now. */
    private void load(Visit visit, Consumer<Map<String, Shelf>> next) {
        Player player = visit.player();
        UUID uuid = player.getUniqueId();
        if (!this.desk.canReach(player, visit.place())) {
            this.messages.send(player, "storage.too-far");
            return;
        }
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
        List<ActionButton> buttons = new ArrayList<>();
        for (StationBase base : stations(shelves)) {
            Shelf shelf = shelves.getOrDefault(base.id(), Shelf.EMPTY);
            int used =
                    shelf.stacks().values().stream().mapToInt(Integer::intValue).sum();
            int slots = shelf.stacks().size() * Compartment.SLOTS;
            Component label = this.messages.text("storage.menu.station", base.name(), used, slots);
            buttons.add(this.dialogs.button(
                    label,
                    Material.ENDER_CHEST,
                    (clicker, view) -> load(
                            visit,
                            now -> showCompartments(visit, base, now.getOrDefault(base.id(), Shelf.EMPTY), null))));
        }
        this.dialogs.show(
                visit.player(),
                this.messages.text("storage.menu.stations"),
                List.of(text(this.messages.text("storage.menu.which-station"))),
                List.of(),
                buttons,
                MenuDialogs.COLUMNS,
                close());
    }

    /** Those of this server, and others in which the player has something. */
    private List<StationBase> stations(Map<String, Shelf> shelves) {
        List<StationBase> stations = new ArrayList<>(this.bases.all());
        List<String> known = stations.stream().map(StationBase::id).toList();
        shelves.keySet().stream()
                .filter(id -> !known.contains(id))
                .sorted()
                .map(StationBases::missing)
                .forEach(stations::add);
        return stations;
    }
    // endregion

    // region Compartments
    /** @param result of buying one, on top */
    private void showCompartments(Visit visit, StationBase base, Shelf shelf, @Nullable Component result) {
        List<ActionButton> buttons = new ArrayList<>();
        shelf.stacks()
                .forEach((number, used) -> buttons.add(this.dialogs.button(
                        this.messages.text("storage.menu.compartment", number, used, Compartment.SLOTS),
                        Material.CHEST,
                        (clicker, view) -> enter(visit, base, number))));
        Optional<String> price = this.till.price(shelf.next());
        price.ifPresent(cost -> buttons.add(this.dialogs.button(
                this.messages.text("storage.menu.buy", shelf.next(), cost),
                Material.GOLD_INGOT,
                (clicker, view) -> confirm(visit, base, shelf.next(), cost))));
        List<DialogBody> body = new ArrayList<>();
        if (result != null) body.add(text(result));
        body.add(text(this.messages.text("storage.menu.own")));
        if (shelf.isDelivered()) body.add(text(this.messages.text("storage.menu.delivered")));
        ActionButton exit =
                visit.isForAll() ? back(() -> load(visit, shelves -> showStations(visit, shelves))) : close();
        this.dialogs.show(
                visit.player(),
                this.messages.text("storage.menu.title", base.name()),
                body,
                List.of(),
                buttons,
                MenuDialogs.COLUMNS,
                exit);
    }

    private void enter(Visit visit, StationBase base, int number) {
        Player player = visit.player();
        if (!this.desk.canReach(player, visit.place())) {
            this.messages.send(player, "storage.too-far");
            return;
        }
        this.desk.open(
                player,
                new Compartment(player.getUniqueId(), base.id(), number),
                this.messages.text("storage.menu.compartment-title", base.name(), number),
                visit.place());
    }

    private void confirm(Visit visit, StationBase base, int number, String price) {
        List<ActionButton> buttons = List.of(this.dialogs.button(
                this.messages.text("storage.menu.buy-now", price), Material.GOLD_INGOT, (clicker, view) -> {
                    buy(visit, base, number);
                }));
        this.dialogs.show(
                visit.player(),
                this.messages.text("storage.menu.title", base.name()),
                List.of(text(this.messages.text("storage.menu.buy-question", number, Compartment.SLOTS, price))),
                List.of(),
                buttons,
                MenuDialogs.COLUMNS,
                back(() -> show(visit, base, null)));
    }

    private void buy(Visit visit, StationBase base, int number) {
        Player player = visit.player();
        if (!this.desk.canReach(player, visit.place())) {
            this.messages.send(player, "storage.too-far");
            return;
        }
        this.till.buy(player, new Compartment(player.getUniqueId(), base.id(), number), result -> {
            // Also in the chat, where it stays
            player.sendMessage(result);
            if (this.desk.canReach(player, visit.place())) show(visit, base, result);
        });
    }

    private void show(Visit visit, StationBase base, @Nullable Component result) {
        load(visit, shelves -> showCompartments(visit, base, shelves.getOrDefault(base.id(), Shelf.EMPTY), result));
    }
    // endregion

    private ActionButton back(Runnable to) {
        return this.dialogs.button(this.messages.text("menu.back"), Material.ARROW, (clicker, view) -> to.run());
    }

    private ActionButton close() {
        return this.dialogs.button(this.messages.text("menu.close"), Material.BARRIER, (clicker, view) -> {});
    }

    private static DialogBody text(Component text) {
        return DialogBody.plainMessage(text);
    }
}
