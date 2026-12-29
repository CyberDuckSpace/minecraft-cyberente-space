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

import de.datenente.cyberente.core.CyberEnteCore;
import de.datenente.cyberente.menu.Menus;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.menus.SpaceMenus;
import de.datenente.cyberente.space.menus.Windows;
import de.datenente.cyberente.space.payments.Cashier;
import de.datenente.cyberente.space.storage.ChestClicks;
import de.datenente.cyberente.space.storage.Growth;
import de.datenente.cyberente.space.storage.StationBases;
import de.datenente.cyberente.space.storage.StorageModule;
import java.time.Clock;
import java.util.List;
import java.util.function.BooleanSupplier;
import org.bukkit.plugin.java.JavaPlugin;

/** Puts the chest together that all players of a station share. */
public final class StationChestModule {

    /** Tables it needs in the database of the storage. */
    public static final List<Class<?>> ENTITIES =
            List.of(SQLStationChest.class, SQLChestTrade.class, SQLChestPayment.class);

    /** What it needs of the plugins. */
    public record Services(
            JavaPlugin plugin, CyberEnteCore core, TaskScheduler scheduler, Messages messages, StationBases bases) {}

    private final ChestDesk desk;

    /** @param growth what more room costs, for all together */
    public StationChestModule(
            Services services, StorageModule storage, Cashier cashier, Growth growth, BooleanSupplier enabled) {
        TaskScheduler scheduler = services.scheduler();
        Messages messages = services.messages();
        ChestDatabase database = new ChestDatabase(storage.connection(), storage.server(), Clock.systemUTC());
        this.desk = new ChestDesk(scheduler, messages, database, enabled);
        this.desk.start();
        ChestFunds funds = new ChestFunds(storage.connection(), storage.server(), growth);
        ChestPayments payments = new ChestPayments(scheduler, funds, cashier);
        payments.start();
        Menus menus = SpaceMenus.trade(services.core(), messages);
        ChestMenu menu = new ChestMenu(
                messages,
                menus,
                new Windows(scheduler, messages, menus),
                database,
                this.desk,
                payments,
                growth,
                cashier::money);
        ChestClicks clicks = new ChestClicks(messages, services.bases());
        services.plugin()
                .getServer()
                .getPluginManager()
                .registerEvents(new ChestListener(scheduler, clicks, menu, this.desk, enabled), services.plugin());
    }

    /** The server stops. Before the storage closes the database. */
    public void close() {
        this.desk.shutdown();
    }
}
