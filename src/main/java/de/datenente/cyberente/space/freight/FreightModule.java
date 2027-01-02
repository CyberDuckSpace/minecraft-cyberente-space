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
import de.datenente.cyberente.serverdata.DataKind;
import de.datenente.cyberente.space.auction.AuctionAccess;
import de.datenente.cyberente.space.auction.AuctionConfig;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.features.Features;
import de.datenente.cyberente.space.menus.SpaceMenus;
import de.datenente.cyberente.space.menus.Windows;
import de.datenente.cyberente.space.modes.SpaceMode;
import de.datenente.cyberente.space.npc.PackPictures;
import de.datenente.cyberente.space.payments.Cashier;
import de.datenente.cyberente.space.storage.StationBases;
import de.datenente.cyberente.space.storage.StorageModule;
import de.datenente.cyberente.space.vehicles.ship.cargo.Freighters;
import java.time.Clock;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

/** Puts the pickup orders together: loading crates, their orders and the trips of the carriers. */
public final class FreightModule {

    /** Tables it needs in the database of the storage. */
    public static final List<Class<?>> ENTITIES = List.of(SQLCrate.class, SQLOrder.class, SQLCargoBox.class);

    /** What it needs of the plugins. */
    public record Services(
            JavaPlugin plugin,
            CyberEnteCore core,
            TaskScheduler scheduler,
            Messages messages,
            Features features,
            StationBases bases,
            Freighters freighters,
            PackPictures pictures) {}

    private final OrderMenu orders;
    private final PostMenu posting;
    private final CrateYard yard;
    private final FreightTrips running;
    private final BoxLink boxes = new BoxLink();
    private final FreightRows rows;

    /** @param boxItem a cargo box as {@code StoredItems#write} makes it: the customer gets it back empty */
    public FreightModule(
            Services services,
            StorageModule storage,
            Cashier cashier,
            AuctionConfig.Orders limits,
            Function<BoxSize, byte[]> boxItem) {
        JavaPlugin plugin = services.plugin();
        Messages messages = services.messages();
        TaskScheduler scheduler = services.scheduler();
        StationBases bases = services.bases();
        BooleanSupplier enabled = services.features().when(Feature.PICKUP_ORDERS);
        Clock clock = Clock.systemUTC();

        this.rows = new FreightRows(
                services.core().getCoreConfig().getDataScopes().key(DataKind.SPACE),
                storage.crates(),
                storage.deliveries(),
                cashier.payouts());
        FreightDatabase crates = new FreightDatabase(storage.connection(), storage.server(), this.rows, limits, clock);
        TripDatabase trips =
                new TripDatabase(storage.connection(), storage.server(), this.rows, limits, clock, boxItem);
        ArrivalDatabase arrivals =
                new ArrivalDatabase(storage.connection(), storage.server(), this.rows, limits, clock, boxItem);
        this.running = new FreightTrips(
                plugin.getLogger(),
                scheduler,
                messages,
                trips,
                cashier,
                bases,
                services.freighters(),
                this.boxes,
                enabled);
        this.running.start();
        ArrivalNews news = new ArrivalNews(scheduler, messages, arrivals, cashier, bases);
        FreightDesk desk = new FreightDesk(
                plugin.getLogger(),
                scheduler,
                messages,
                crates,
                arrivals,
                new FreightDesk.Ears(this.running::forget, this.boxes::changed, news::tell),
                cashier);
        desk.start();

        CrateItem item = new CrateItem(messages);
        item.registerRecipe(plugin);
        // Once there are cargo boxes nobody needs new ones
        BooleanSupplier hasCrates = () -> enabled.getAsBoolean() && !this.boxes.isOn();
        services.core().getExtraItems().add(CrateItem.ID, hasCrates, item::create);
        this.yard = new CrateYard(scheduler, messages, crates, bases, item, enabled);
        Windows windows = new Windows(scheduler, messages, SpaceMenus.trade(services.core(), messages));
        OrderMenu.Parts parts = new OrderMenu.Parts(
                messages,
                windows,
                new AuctionAccess(messages, windows, cashier::money, SpaceMode.of(services.core()), enabled),
                crates,
                trips,
                this.running,
                desk,
                this.yard,
                bases,
                new OrderTexts(messages, bases, limits, clock),
                this.boxes);
        this.orders = new OrderMenu(parts);
        this.posting = new PostMenu(parts, limits);
        CrateMenu crateMenu = new CrateMenu(
                parts,
                this.orders,
                storage,
                this.posting,
                services.features().when(Feature.STORAGE),
                services.pictures());
        listen(plugin, this.running);
        listen(plugin, news);
        listen(plugin, new CrateListener(item, this.yard, crateMenu));
        listen(plugin, new SwitchedRecipe(recipe -> CrateItem.isCrate(recipe.getResult()), hasCrates));
    }

    /** The name of whom a loading crate belongs to; empty for every other block. On the region of the block. */
    public Optional<String> crateOwner(Block block) {
        return CrateItem.read(block).map(Crate::ownerName);
    }

    // region Cargo boxes
    public void connect(BoxWorld world) {
        this.boxes.connect(world);
    }

    /** Crates, orders and boxes in the database, for the cargo boxes. */
    public FreightRows rows() {
        return this.rows;
    }

    /** Asks for station, time and wage and posts the order. On the player's thread. */
    public void post(Player owner, CargoBox box) {
        this.posting.open(owner, new FreightDatabase.Contents(crate(box), box.stacks(), null));
    }

    private static Crate crate(CargoBox box) {
        BoxPlace place = box.place();
        return new Crate(
                box.id(), box.owner(), box.ownerName(), place.world(), place.blockX(), place.blockY(), place.blockZ());
    }

    /** The order of a box with what this player can do about it. On the player's thread. */
    public void show(Player player, Order order) {
        this.orders.order(player, order);
    }

    /** The carrier has loaded or moved the goods. From any thread. */
    public void moved(UUID carrier) {
        this.running.refresh(carrier);
    }

    /** Whether this is a loading crate from before there were boxes. */
    public static boolean isCrate(ItemStack item) {
        return CrateItem.isCrate(item);
    }

    /** Takes the block of a loading crate away that is a box now. On the region of the place. */
    public static void clearBlock(Location place, UUID box) {
        Block block = place.getBlock();
        boolean isLeftOver =
                CrateItem.read(block).filter(crate -> crate.id().equals(box)).isPresent();
        if (isLeftOver) block.setType(Material.AIR);
    }
    // endregion

    private static void listen(JavaPlugin plugin, Listener listener) {
        plugin.getServer().getPluginManager().registerEvents(listener, plugin);
    }

    /** The list of orders, or that they are switched off. On the player's thread. */
    public void open(Player player) {
        this.orders.open(player);
    }
}
