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
package de.datenente.cyberente.space.shop;

import de.datenente.cyberente.core.CyberEnteCore;
import de.datenente.cyberente.features.SwitchedCommand;
import de.datenente.cyberente.hibernate.PluginDatabase;
import de.datenente.cyberente.menu.MenuButton;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.npc.NpcKind;
import de.datenente.cyberente.quickmenu.MenuHandout;
import de.datenente.cyberente.quickmenu.QuickMenu;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.serverdata.DataKind;
import de.datenente.cyberente.space.bases.BaseDirectory;
import de.datenente.cyberente.space.bases.BasesCommand;
import de.datenente.cyberente.space.bases.OfficialBase;
import de.datenente.cyberente.space.build.AdminItem;
import de.datenente.cyberente.space.features.CreativeFree;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.features.Features;
import de.datenente.cyberente.space.lobby.LobbyGenerator;
import de.datenente.cyberente.space.menus.SpaceMenus;
import de.datenente.cyberente.space.missions.gear.ToolShop;
import de.datenente.cyberente.space.modes.SpaceMode;
import de.datenente.cyberente.space.moon.station.LandingPads;
import de.datenente.cyberente.space.moon.station.MoonStation;
import de.datenente.cyberente.space.npc.NpcItem;
import de.datenente.cyberente.space.npc.NpcMarker;
import de.datenente.cyberente.space.npc.NpcPerson;
import de.datenente.cyberente.space.npc.NpcPlacer;
import de.datenente.cyberente.space.npc.NpcPlaces;
import de.datenente.cyberente.space.npc.NpcSkin;
import de.datenente.cyberente.space.npc.PackPictures;
import de.datenente.cyberente.space.npc.StationNpcs;
import de.datenente.cyberente.space.planets.PlanetStation;
import de.datenente.cyberente.space.suit.SuitRules;
import java.time.Clock;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.logging.Logger;
import java.util.stream.Stream;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;

/** Puts the shop together: what it sells, the windows, the payment, the shopkeeper and the button in the quick menu. */
public final class ShopModule {

    private static final ShopTill.Counter COUNTER = new ShopTill.Counter(
            "shop",
            new ShopTill.Texts(
                    "shop.no-money",
                    "shop.order.open",
                    "shop.full",
                    "shop.order.kept",
                    "shop.not-enough",
                    "shop.order.full",
                    "shop.bought"));

    /** What the shop needs of the plugins. */
    public record Services(
            JavaPlugin plugin,
            CyberEnteCore core,
            QuickMenu quickMenu,
            TaskScheduler scheduler,
            Messages messages,
            Features features,
            StationNpcs npcs,
            PackPictures pictures,
            NpcPlaces places,
            SuitRules suits,
            MenuHandout gift) {}

    private final Services services;
    private final Command command;
    private final SaleDesk desk;
    private final ShopGuide guide;
    private final ShopStations stations;
    private final OfferMenu offers;
    private final ShopMenu menu;
    private final ShopStock stock;
    private final BaseDirectory bases;
    private final NpcKind seller;

    /** The stations in which Nova has a place. */
    private final Supplier<Stream<ShopStation>> keepers;

    /**
     * @param bases can have goods of their own
     * @param database with {@link SalesDatabase#ENTITIES}; asked when it is needed
     */
    public ShopModule(
            Services services,
            MoonStation station,
            LandingPads pads,
            List<PlanetStation> planets,
            BaseDirectory bases,
            Supplier<PluginDatabase> database) {
        this.services = services;
        this.bases = bases;
        CyberEnteCore core = services.core();
        TaskScheduler scheduler = services.scheduler();
        Messages messages = services.messages();
        Features features = services.features();
        Logger logger = services.plugin().getLogger();
        BooleanSupplier enabled = features.when(Feature.SHOP);
        BooleanSupplier selling = features.when(Feature.SELLING);
        BooleanSupplier ownGoods = features.when(Feature.STATION_SHOPS);

        ShopItems items = new ShopItems(core.getExtraItems());
        Clock clock = Clock.systemDefaultZone();
        ShopStock stock = new ShopStock(
                logger, scheduler, messages, services.plugin().getDataFolder().toPath(), items, clock);
        this.stock = stock;
        // All plugins have added their items and recipes by then
        scheduler.runGlobalLater(stock::check, 1L);
        this.stations = new ShopStations(messages, bases);
        this.offers = new OfferMenu(messages, SpaceMenus.trade(core, messages), this.stations, ownGoods);

        SpaceMode mode = SpaceMode.of(core);
        this.desk = new SaleDesk(
                new SaleDesk.Services(logger, scheduler, messages, mode::money, core.getSlotPictures(), clock),
                new SalesDatabase(database, core.getCoreConfig().getDataScopes().key(DataKind.MISSIONS)),
                stock.buyList(),
                new PurchaseList(
                        messages,
                        SpaceMenus.trade(core, messages),
                        stock.buyList(),
                        items,
                        this.stations,
                        ownGoods,
                        core.getResourcePackPlayers()::hasPack),
                stock::dailyLimit,
                selling,
                ownGoods);
        listen(new SaleListener(this.desk));
        Shopkeeper vega = vega(stock.buyer().name(), station, pads, selling);
        vega.moveIn(station, pads);
        planets.forEach(planet -> vega.moveIn(planet, planet::buyerPlace));

        ShopTill till = new ShopTill(COUNTER, logger, scheduler, messages, mode, CreativeFree.of(features));
        listen(till);
        // The menu asks whether somebody is at the shopkeeper, and she opens the menu
        AtomicReference<ShopMenu> window = new AtomicReference<>();
        Shopkeeper nova =
                nova(station, pads, enabled, (player, at) -> window.get().openAt(player, at));
        ShopMenu menu = new ShopMenu(
                scheduler,
                messages,
                SpaceMenus.trade(core, messages),
                mode,
                stock::groups,
                items,
                till,
                new ShopMenu.Rules(
                        enabled,
                        ownGoods,
                        nova::isNear,
                        this.stations,
                        core.getResourcePackPlayers()::hasPack,
                        services.pictures(),
                        services.suits()),
                services.gift());
        window.set(menu);
        this.menu = menu;
        nova.moveIn(station, pads);
        planets.forEach(planet -> nova.moveIn(planet, planet::shopPlace));
        this.keepers = nova::stations;
        this.seller = nova.kind();
        services.places().watch(this.seller);
        this.guide = new ShopGuide(
                messages, mode::money, stock::groups, items, features.when(Feature.OWN_GEAR), ownGoods, this.keepers);

        services.quickMenu()
                .addButton(new MenuButton(
                        messages.text("menu.shop"), ShopCommand.PERMISSION, enabled, Material.EMERALD, menu::open));
        this.command = new SwitchedCommand(new ShopCommand(menu, this.stations, stock::reset, messages), enabled);
    }

    private Shopkeeper nova(
            MoonStation station, LandingPads pads, BooleanSupplier enabled, BiConsumer<Player, ShopStation> onClick) {
        Messages messages = this.services.messages();
        NpcPerson person = new NpcPerson(
                NpcSkin.NOVA,
                NpcMarker.SHOP,
                messages.text("shop.npc.name"),
                messages.text("shop.npc.description"),
                player -> messages.text("shop.npc.greeting", player.getName()));
        return keeper(
                Shopkeeper.SELLS,
                person,
                new Shopkeeper.Places(LobbyGenerator::shopPlace, station::shopPlace, pads::shopPlace),
                enabled,
                onClick);
    }

    private Shopkeeper vega(String name, MoonStation station, LandingPads pads, BooleanSupplier enabled) {
        Messages messages = this.services.messages();
        NpcPerson person = new NpcPerson(
                NpcSkin.VEGA,
                NpcMarker.SELL,
                messages.text("sell.npc.name", name),
                messages.text("sell.npc.description"),
                player -> messages.text("sell.npc.greeting", name, player.getName()));
        return keeper(
                Shopkeeper.BUYS,
                person,
                new Shopkeeper.Places(LobbyGenerator::buyerPlace, station::buyerPlace, pads::buyerPlace),
                enabled,
                this.desk::open);
    }

    private Shopkeeper keeper(
            String kind,
            NpcPerson person,
            Shopkeeper.Places places,
            BooleanSupplier enabled,
            BiConsumer<Player, ShopStation> onClick) {
        Shopkeeper keeper = new Shopkeeper(
                this.services.npcs(),
                this.services.core().getNpcs(),
                kind,
                person,
                places,
                enabled,
                this.stations,
                this.offers,
                onClick);
        listen(keeper);
        return keeper;
    }

    private void listen(Listener listener) {
        this.services.plugin().getServer().getPluginManager().registerEvents(listener, this.services.plugin());
    }

    /** At a stall in the town. On the player's thread. */
    public void openMarket(Player player) {
        this.menu.openAt(player, ShopStation.TOWN);
    }

    /**
     * Shows what this base sells, as {@code /shop base} does; empty if nobody sells there now. Nova only stands in the main
     * stations by herself. Others count as soon as an admin has placed her there, a side base also with goods of its own.
     * From any thread.
     */
    public Optional<Consumer<Player>> goodsIn(OfficialBase base) {
        if (!this.services.features().isOn(Feature.SHOP)) return Optional.empty();
        return stationOf(base).map(station -> player -> this.menu.lookAt(player, station));
    }

    private Optional<ShopStation> stationOf(OfficialBase base) {
        return switch (base.kind()) {
            case TOWN -> Optional.of(ShopStation.TOWN);
            case MAIN, SPACE_STATION -> {
                ShopStation station = ShopStation.of(base.place().getWorld());
                yield this.keepers.get().anyMatch(station::equals) ? Optional.of(station) : Optional.empty();
            }
            case SIDE -> {
                ShopStation station = new ShopStation(BaseDirectory.baseId(base));
                boolean hasGoods = this.services.features().isOn(Feature.STATION_SHOPS)
                        && this.stock.groups().stream()
                                .anyMatch(group -> group.stations().contains(station));
                yield hasGoods || hasSeller(base) ? Optional.of(station) : Optional.empty();
            }
            case OWN ->
                hasSeller(base) ? Optional.of(ShopStation.of(base.place().getWorld())) : Optional.empty();
        };
    }

    private boolean hasSeller(OfficialBase base) {
        return this.services
                .places()
                .all()
                .filter(npc -> npc.kind().equals(this.seller.id()))
                .anyMatch(npc -> this.bases
                        .baseAt(npc.place().getBlock())
                        .filter(other -> other.id().equals(base.id()))
                        .isPresent());
    }

    /** Places another Nova. */
    public AdminItem sellerItem(NpcPlacer placer) {
        return new NpcItem(
                this.services.messages(),
                placer,
                new NpcItem.Person(
                        "trader",
                        new AdminItem.Texts("build.item.trader", "build.item.trader.info"),
                        BasesCommand.ADMIN_PERMISSION,
                        Material.WANDERING_TRADER_SPAWN_EGG,
                        this.services.features().when(Feature.SHOP),
                        place -> this.seller));
    }

    /** For the missions. */
    public ToolShop guide() {
        return this.guide;
    }

    /** The server stops: gives back what lies in open windows. */
    public void close() {
        this.desk.shutdown();
    }

    /** {@code /shop}. */
    public Command command() {
        return this.command;
    }
}
