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
package de.datenente.cyberente.space.cargo;

import de.datenente.cyberente.core.CyberEnteCore;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.features.Features;
import de.datenente.cyberente.space.freight.BoxDatabase;
import de.datenente.cyberente.space.freight.BoxDatabase.Placing;
import de.datenente.cyberente.space.freight.BoxDatabase.Step;
import de.datenente.cyberente.space.freight.BoxSize;
import de.datenente.cyberente.space.freight.BoxWorld;
import de.datenente.cyberente.space.freight.CargoBox;
import de.datenente.cyberente.space.freight.FreightModule;
import de.datenente.cyberente.space.gravity.HeavyObject;
import de.datenente.cyberente.space.gravity.HeavyObjects;
import de.datenente.cyberente.space.menus.SpaceMenus;
import de.datenente.cyberente.space.menus.Windows;
import de.datenente.cyberente.space.storage.StationBases;
import de.datenente.cyberente.space.storage.StorageModule;
import de.datenente.cyberente.space.storage.StoredItems;
import de.datenente.cyberente.space.tools.CraftingGuard;
import de.datenente.cyberente.space.vehicles.ship.ShipCargo;
import de.datenente.cyberente.space.vehicles.ship.cargo.CargoShips;
import de.datenente.cyberente.space.waiting.WaitingRoom;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;

/** Puts the cargo boxes together: as items, in the world and in the ships. Where each one is, {@link BoxDatabase} says. */
public final class CargoModule {

    /** What it needs of the plugins. */
    public record Services(
            JavaPlugin plugin,
            CyberEnteCore core,
            TaskScheduler scheduler,
            Messages messages,
            Features features,
            StationBases bases,
            CargoShips ships,
            HeavyObjects heavy) {}

    private final CargoDecks decks;

    /** @param maxBoxes how many a player can have at the same time */
    public CargoModule(Services services, StorageModule storage, FreightModule freight, int maxBoxes) {
        TaskScheduler scheduler = services.scheduler();
        Messages messages = services.messages();
        Features features = services.features();
        StationBases bases = services.bases();
        BooleanSupplier enabled = features.when(Feature.CARGO_BOXES);
        BooleanSupplier hasOrders = features.when(Feature.PICKUP_ORDERS);
        Clock clock = Clock.systemUTC();

        BoxItem item = new BoxItem(messages);
        for (BoxSize size : BoxSize.values()) {
            services.core().getExtraItems().add(BoxItem.id(size), enabled, () -> item.create(size));
        }
        BoxDatabase database = new BoxDatabase(storage.connection(), storage.server(), freight.rows(), maxBoxes, clock);
        BoxAccess access = new BoxAccess(player -> services.core().getParties().flatMap(parties -> parties.of(player)));
        StandingBox.Services[] standing = new StandingBox.Services[1];
        BoxYard yard = new BoxYard(
                new BoxYard.Services(scheduler, database, services.heavy(), enabled),
                id -> new StandingBox(standing[0], id),
                FreightModule::clearBlock);

        WaitingRoom waiting = new WaitingRoom(scheduler);
        Function<Player, PlayerBoxTrader> traders =
                player -> new PlayerBoxTrader(player, waiting.of(player), item, messages);
        BoxTrades trades = new BoxTrades(
                book(database),
                (player, ticks, work) -> waiting.visit(player, ticks, here -> work.accept(traders.apply(here))),
                yard::accept);

        BoxMenu menu = new BoxMenu(new BoxMenu.Services(
                messages,
                new Windows(scheduler, messages, SpaceMenus.trade(services.core(), messages)),
                database,
                yard,
                access,
                new BoxTexts(messages, bases),
                bases,
                storage,
                freight,
                () -> enabled.getAsBoolean() && hasOrders.getAsBoolean(),
                features.when(Feature.STORAGE),
                itemBytes(messages),
                (player, box) -> pack(trades, traders.apply(player), box),
                clock));
        this.decks = new CargoDecks(
                new CargoDecks.Services(
                        scheduler,
                        messages,
                        database,
                        yard,
                        services.heavy(),
                        bases,
                        services.ships(),
                        access,
                        enabled),
                menu,
                freight::moved);
        menu.connect(this.decks);
        standing[0] = new StandingBox.Services(yard, database, access, menu, this.decks, messages);
        freight.connect(world(services.ships(), yard, menu, enabled));
        yard.start(this.decks::changed);
        PluginManager events = services.plugin().getServer().getPluginManager();
        events.registerEvents(
                new BoxListener(messages, services.heavy(), bases, trades, traders, enabled), services.plugin());
        // They are paper: no book and no map
        events.registerEvents(
                new CraftingGuard(List.of(stack -> BoxItem.size(stack).isPresent())), services.plugin());
    }

    /** An empty box as {@link StoredItems#write} makes it, for the storage of a player. */
    public static Function<BoxSize, byte[]> itemBytes(Messages messages) {
        BoxItem item = new BoxItem(messages);
        return size -> StoredItems.write(new ItemStack[] {item.create(size)});
    }

    private static void pack(BoxTrades trades, PlayerBoxTrader trader, CargoBox box) {
        if (trades.goOn(trader)) trader.tell("cargo.busy");
        else trades.start(trader, BoxTrade.packing(trader.group(), box.id(), box.size()));
    }

    private static BoxTrades.Book book(BoxDatabase database) {
        return new BoxTrades.Book() {
            @Override
            public CompletableFuture<Step> place(Placing placing) {
                return database.place(placing);
            }

            @Override
            public CompletableFuture<Step> pack(UUID box, UUID trade) {
                return database.pack(box, trade);
            }
        };
    }

    /** For the pickup orders. */
    private static BoxWorld world(CargoShips ships, BoxYard yard, BoxMenu menu, BooleanSupplier enabled) {
        return new BoxWorld() {
            @Override
            public boolean isOn() {
                return enabled.getAsBoolean();
            }

            @Override
            public void changed(UUID box) {
                yard.changed(box);
            }

            @Override
            public boolean stands(UUID box, Location near, double distance) {
                HeavyObject object = yard.object(box);
                if (object == null || !object.isResting() || yard.isBusy(box)) return false;
                Location place = object.location();
                return place.getWorld().equals(near.getWorld()) && place.distanceSquared(near) <= distance * distance;
            }

            @Override
            public boolean isShipNear(UUID ship, Location near, double distance) {
                return ships.isNear(ship, near, distance);
            }

            @Override
            public void showOwn(Player player) {
                menu.showOwn(player);
            }
        };
    }

    /** For the ships. */
    public ShipCargo ships() {
        return this.decks;
    }
}
