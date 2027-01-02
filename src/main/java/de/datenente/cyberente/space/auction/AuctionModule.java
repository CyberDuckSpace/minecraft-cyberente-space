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
package de.datenente.cyberente.space.auction;

import de.datenente.cyberente.core.CyberEnteCore;
import de.datenente.cyberente.features.SwitchedCommand;
import de.datenente.cyberente.menu.MenuButton;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.npc.Npcs;
import de.datenente.cyberente.quickmenu.QuickMenu;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.features.Features;
import de.datenente.cyberente.space.lobby.StationBoard;
import de.datenente.cyberente.space.menus.SpaceMenus;
import de.datenente.cyberente.space.menus.Windows;
import de.datenente.cyberente.space.modes.SpaceMode;
import de.datenente.cyberente.space.npc.KindMarker;
import de.datenente.cyberente.space.npc.NpcMarker;
import de.datenente.cyberente.space.npc.NpcMarkers;
import de.datenente.cyberente.space.payments.Cashier;
import de.datenente.cyberente.space.storage.StationBases;
import de.datenente.cyberente.space.storage.StorageModule;
import java.time.Clock;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

/** Puts the auction house together: offers, windows, the NPC, the button in the quick menu and {@code /auction}. */
public final class AuctionModule {

    /** Tables it needs in the database of the storage. */
    public static final List<Class<?>> ENTITIES = List.of(SQLOffer.class, SQLOfferChange.class);

    /** Word for {@code /npc create}. */
    public static final String NPC_KIND = Auctioneer.KIND;

    /** What it needs of the plugins. */
    public record Services(
            JavaPlugin plugin,
            CyberEnteCore core,
            QuickMenu quickMenu,
            TaskScheduler scheduler,
            Messages messages,
            Features features,
            StationBases bases,
            NpcMarkers markers) {}

    private final SellCounter counter;
    private final Command command;

    /** @param orders opens the pickup orders, or says that they are switched off */
    public AuctionModule(
            Services services,
            StorageModule storage,
            Cashier cashier,
            AuctionConfig.Offers limits,
            Consumer<Player> orders) {
        Messages messages = services.messages();
        TaskScheduler scheduler = services.scheduler();
        Clock clock = Clock.systemUTC();
        AuctionDatabase database =
                new AuctionDatabase(storage.connection(), cashier.payouts(), storage.deliveries(), limits, clock);
        AuctionHouse house = new AuctionHouse(services.plugin().getLogger(), scheduler, messages, database, cashier);
        house.start();
        ConsignmentDesk desk = new ConsignmentDesk(scheduler, messages, database, services.bases());
        services.plugin().getServer().getPluginManager().registerEvents(desk, services.plugin());

        BooleanSupplier hasOrders = services.features().when(Feature.PICKUP_ORDERS);
        BooleanSupplier hasOffers = services.features().when(Feature.AUCTION);
        BooleanSupplier enabled = () -> hasOffers.getAsBoolean() || hasOrders.getAsBoolean();
        Windows windows = new Windows(scheduler, messages, SpaceMenus.trade(services.core(), messages));
        AuctionAccess access =
                new AuctionAccess(messages, windows, cashier::money, SpaceMode.of(services.core()), hasOffers);
        this.counter = new SellCounter(
                new SellTexts(messages, limits),
                new ItemFacts(messages),
                windows,
                services.core().getSlotPictures(),
                database,
                desk,
                access);
        services.plugin()
                .getServer()
                .getPluginManager()
                .registerEvents(new SellListener(scheduler, this.counter), services.plugin());
        SellerMenu seller =
                new SellerMenu(messages, windows, database, services.bases(), this.counter, limits, access, clock);
        AuctionMenu menu = new AuctionMenu(
                messages, windows, database, house, services.bases(), this.counter, seller, access, hasOrders, orders);
        services.quickMenu()
                .addButton(new MenuButton(
                        messages.text("menu.auction"),
                        AuctionAccess.PERMISSION,
                        enabled,
                        Material.GOLD_INGOT,
                        menu::open));
        StationBoard board = new StationBoard(
                scheduler,
                StationBoard.Place.OFFERS,
                hasOffers,
                new OffersBoard(messages, database, cashier::money),
                menu::open);
        services.plugin().getServer().getPluginManager().registerEvents(board, services.plugin());
        board.start();
        Npcs npcs = services.core().getNpcs();
        npcs.register(new Auctioneer(messages, menu::open));
        services.plugin()
                .getServer()
                .getPluginManager()
                .registerEvents(
                        new KindMarker(npcs, services.markers(), Auctioneer.KIND, NpcMarker.AUCTION, enabled),
                        services.plugin());
        this.command = new SwitchedCommand(new AuctionCommand(menu, this.counter, seller, orders, messages), enabled);
    }

    /** While the plugin can still close windows. */
    public void close() {
        this.counter.close();
    }

    /** {@code /auction}. */
    public Command command() {
        return this.command;
    }
}
