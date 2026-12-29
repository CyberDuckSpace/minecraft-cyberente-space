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
package de.datenente.cyberente.space.freight;

import de.datenente.cyberente.core.CyberEnteCore;
import de.datenente.cyberente.features.SwitchedRecipe;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.auction.AuctionAccess;
import de.datenente.cyberente.space.auction.AuctionConfig;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.features.Features;
import de.datenente.cyberente.space.menus.SpaceMenus;
import de.datenente.cyberente.space.menus.Windows;
import de.datenente.cyberente.space.payments.Cashier;
import de.datenente.cyberente.space.storage.StationBases;
import de.datenente.cyberente.space.storage.StorageModule;
import de.datenente.cyberente.space.vehicles.Freighters;
import java.time.Clock;
import java.util.List;
import java.util.function.BooleanSupplier;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;

/** Puts the pickup orders together: loading crates, their orders and the trips of the carriers. */
public final class FreightModule {

    /** Tables it needs in the database of the storage. */
    public static final List<Class<?>> ENTITIES = List.of(SQLCrate.class, SQLOrder.class);

    /** What it needs of the plugins. */
    public record Services(
            JavaPlugin plugin,
            CyberEnteCore core,
            TaskScheduler scheduler,
            Messages messages,
            Features features,
            StationBases bases,
            Freighters freighters) {}

    private final OrderMenu orders;

    public FreightModule(Services services, StorageModule storage, Cashier cashier, AuctionConfig.Orders limits) {
        JavaPlugin plugin = services.plugin();
        Messages messages = services.messages();
        TaskScheduler scheduler = services.scheduler();
        StationBases bases = services.bases();
        BooleanSupplier enabled = services.features().when(Feature.PICKUP_ORDERS);
        Clock clock = Clock.systemUTC();

        FreightDatabase crates = new FreightDatabase(storage.connection(), storage.server(), limits, clock);
        TripDatabase trips = new TripDatabase(storage.connection(), storage.server(), limits, clock);
        FreightTrips running = new FreightTrips(
                plugin.getLogger(), scheduler, messages, trips, cashier, bases, services.freighters(), enabled);
        running.start();
        FreightDesk desk = new FreightDesk(scheduler, messages, crates, trips, running::forget, cashier);
        desk.start();

        CrateItem item = new CrateItem(messages);
        item.registerRecipe(plugin);
        services.core().getExtraItems().add(CrateItem.ID, enabled, item::create);
        CrateYard yard = new CrateYard(scheduler, messages, crates, bases, item, enabled);
        Windows windows = new Windows(scheduler, messages, SpaceMenus.trade(services.core(), messages));
        OrderMenu.Parts parts = new OrderMenu.Parts(
                messages,
                windows,
                new AuctionAccess(messages, windows, cashier::money, enabled),
                crates,
                trips,
                running,
                desk,
                yard,
                bases,
                new OrderTexts(messages, bases, clock));
        this.orders = new OrderMenu(parts);
        CrateMenu menu = new CrateMenu(
                parts, this.orders, storage, limits, services.features().when(Feature.STORAGE));
        listen(plugin, running);
        listen(plugin, new CrateListener(item, yard, menu));
        listen(plugin, new SwitchedRecipe(recipe -> item.isCrate(recipe.getResult()), enabled));
    }

    private static void listen(JavaPlugin plugin, Listener listener) {
        plugin.getServer().getPluginManager().registerEvents(listener, plugin);
    }

    /** The list of orders, or that they are switched off. On the player's thread. */
    public void open(Player player) {
        this.orders.open(player);
    }
}
