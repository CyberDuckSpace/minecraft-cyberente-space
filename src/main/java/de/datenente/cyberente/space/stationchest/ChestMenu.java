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
import de.datenente.cyberente.money.MoneyService;
import de.datenente.cyberente.space.menus.Windows;
import de.datenente.cyberente.space.payments.Cashier.Receipt;
import de.datenente.cyberente.space.storage.Growth;
import de.datenente.cyberente.space.storage.Growth.Step;
import de.datenente.cyberente.space.storage.StationBase;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/**
 * What stands before the chest of a station: its pages, what is paid for more room, and who has put in and taken what. All on
 * the player's thread; every click asks again whether the player still stands there.
 */
final class ChestMenu {

    private static final DateTimeFormatter TIME =
            DateTimeFormatter.ofPattern("dd.MM. HH:mm").withZone(ZoneId.systemDefault());

    private final Messages messages;
    private final Menus menus;
    private final Windows windows;
    private final ChestDatabase database;
    private final ChestDesk desk;
    private final ChestPayments payments;
    private final Growth growth;
    private final Supplier<Optional<MoneyService>> money;

    /** @param money empty while the money is switched off */
    ChestMenu(
            Messages messages,
            Menus menus,
            Windows windows,
            ChestDatabase database,
            ChestDesk desk,
            ChestPayments payments,
            Growth growth,
            Supplier<Optional<MoneyService>> money) {
        this.messages = messages;
        this.menus = menus;
        this.windows = windows;
        this.database = database;
        this.desk = desk;
        this.payments = payments;
        this.growth = growth;
        this.money = money;
    }

    /** At which chest the player stands. */
    private record Visit(Player player, StationBase base, Location place) {}

    void open(Player player, StationBase base, Location place) {
        show(new Visit(player, base, place), null);
    }

    private boolean isAtChest(Visit visit) {
        if (this.desk.canReach(visit.player(), visit.place())) return true;
        this.messages.send(visit.player(), "storage.too-far");
        return false;
    }

    private Component title(Visit visit) {
        return this.messages.text("station-chest.title", visit.base().name());
    }

    // region Pages
    /** @param result of paying, on top */
    private void show(Visit visit, @Nullable Component result) {
        if (!isAtChest(visit)) return;
        this.windows.load(visit.player(), this.database.look(visit.base().id()), chest -> show(visit, chest, result));
    }

    private void show(Visit visit, StationChest chest, @Nullable Component result) {
        List<Component> text = new ArrayList<>();
        if (result != null) text.add(result);
        text.add(this.messages.text("station-chest.shared"));
        List<MenuEntry> buttons = new ArrayList<>();
        chest.pages()
                .forEach((number, page) -> buttons.add(MenuEntry.of(
                        this.messages.text("storage.menu.page", number, page.used(), page.slots()),
                        Material.TRAPPED_CHEST,
                        clicker -> enter(visit, number))));
        this.money
                .get()
                .ifPresent(service -> this.growth
                        .next(chest.funding().sizes())
                        .ifPresent(step -> buttons.add(MenuEntry.of(
                                this.messages.text("station-chest.pay"),
                                Material.GOLD_INGOT,
                                clicker -> showPaying(visit)))));
        buttons.add(MenuEntry.of(
                this.messages.text("station-chest.history"), Material.WRITABLE_BOOK, clicker -> loadHistory(visit)));
        this.windows.show(visit.player(), title(visit), text, buttons);
    }

    private void enter(Visit visit, int number) {
        if (!isAtChest(visit)) return;
        this.desk.open(
                visit.player(),
                new PageKey(visit.base().id(), number),
                this.messages.text("storage.menu.page-title", visit.base().name(), number),
                visit.place());
    }
    // endregion

    // region Paying
    private void showPaying(Visit visit) {
        MoneyService service = this.money.get().orElse(null);
        if (service == null || !isAtChest(visit)) return;
        this.windows.load(visit.player(), this.database.look(visit.base().id()), chest -> {
            Funding funding = chest.funding();
            Step step = this.growth.next(funding.sizes()).orElse(null);
            long missing = funding.missing(this.growth).orElse(0L);
            if (step == null) {
                show(visit, chest, null);
                return;
            }
            Component what = step.isNewPage()
                    ? this.messages.text("station-chest.next-page", step.page())
                    : this.messages.text("station-chest.next-row", Growth.ROW);
            Component state = this.messages.text(
                    "station-chest.paid", service.format(funding.paid()), service.format(step.price()));
            List<MenuEntry> buttons = List.of(
                    MenuEntry.of(
                            this.messages.text("station-chest.pay-rest", service.format(missing)),
                            Material.GOLD_INGOT,
                            clicker -> pay(visit, missing)),
                    MenuEntry.of(
                            this.messages.text("station-chest.pay-some"),
                            Material.GOLD_NUGGET,
                            clicker -> askForAmount(visit)));
            this.windows.show(
                    visit.player(), title(visit), List.of(what, state), buttons, clicker -> show(visit, null));
        });
    }

    private void askForAmount(Visit visit) {
        this.windows.askForMoney(
                visit.player(),
                title(visit),
                List.of(),
                this.messages.text("station-chest.amount"),
                amount -> pay(visit, amount));
    }

    /** At most what is missing at this moment. */
    private void pay(Visit visit, long wanted) {
        MoneyService service = this.money.get().orElse(null);
        if (service == null || !isAtChest(visit)) return;
        Player player = visit.player();
        String base = visit.base().id();
        this.windows.load(player, this.database.look(base), chest -> {
            Optional<Long> missing = chest.funding().missing(this.growth);
            if (missing.isEmpty()) {
                show(visit, chest, null);
                return;
            }
            long amount = Math.min(wanted, missing.get());
            this.windows.load(
                    player, this.payments.pay(ChestPayment.of(base, player.getUniqueId(), amount)), receipt -> {
                        Component result = result(service, amount, receipt);
                        // Also in the chat, where it stays
                        player.sendMessage(result);
                        if (this.desk.canReach(player, visit.place())) show(visit, result);
                    });
        });
    }

    private Component result(MoneyService service, long amount, Receipt receipt) {
        return switch (receipt.outcome()) {
            case PAID ->
                this.messages.text(
                        "station-chest.thanks", service.format(amount), service.formatShort(receipt.balance()));
            case NOT_ENOUGH ->
                this.messages.text(
                        "storage.buy.not-enough", service.format(amount), service.formatBoth(receipt.balance()));
            case GONE -> this.messages.text("storage.grow.gone");
            case LATER -> this.messages.text("station-chest.pay-later");
        };
    }
    // endregion

    // region History
    private void loadHistory(Visit visit) {
        if (!isAtChest(visit)) return;
        this.windows.load(visit.player(), this.database.history(visit.base().id()), entries -> {
            if (entries.isEmpty()) {
                List<Component> text = List.of(this.messages.text("station-chest.history-empty"));
                this.windows.list(visit.player(), title(visit), text, List.of(), clicker -> show(visit, null));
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
                .back(clicker -> show(visit, null));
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
