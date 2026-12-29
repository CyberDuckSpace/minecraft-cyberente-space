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
import de.datenente.cyberente.menu.MenuArea;
import de.datenente.cyberente.menu.MenuButton;
import de.datenente.cyberente.menu.MenuIcon;
import de.datenente.cyberente.menu.Menus;
import de.datenente.cyberente.menu.PluginTab;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.quickmenu.QuickMenu;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.features.Features;
import de.datenente.cyberente.space.lobby.LobbyGenerator;
import de.datenente.cyberente.space.missions.gear.ToolShop;
import de.datenente.cyberente.space.moon.station.LandingPads;
import de.datenente.cyberente.space.moon.station.MoonStation;
import de.datenente.cyberente.space.npc.NpcPerson;
import de.datenente.cyberente.space.npc.NpcSkin;
import de.datenente.cyberente.space.npc.StationNpcs;
import java.time.Clock;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.logging.Logger;
import java.util.stream.Collectors;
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
            StationNpcs npcs) {}

    private final Services services;
    private final Command command;
    private final SaleDesk desk;
    private final ShopGuide guide;

    /** @param database with {@link SalesDatabase#ENTITIES}; asked when it is needed */
    public ShopModule(Services services, MoonStation station, LandingPads pads, Supplier<PluginDatabase> database) {
        this.services = services;
        CyberEnteCore core = services.core();
        TaskScheduler scheduler = services.scheduler();
        Messages messages = services.messages();
        Features features = services.features();
        Logger logger = services.plugin().getLogger();
        BooleanSupplier enabled = features.when(Feature.SHOP);
        BooleanSupplier selling = features.when(Feature.SELLING);
        BooleanSupplier ownGoods = features.when(Feature.STATION_SHOPS);

        ShopItems items = new ShopItems(core.getExtraItems());
        ShopCatalog catalog =
                new ShopConfig(logger).load(services.plugin().getDataFolder().toPath());
        BuyList buyList = new BuyList(items);
        // All plugins have added their items and recipes by then
        scheduler.runGlobalLater(
                () -> {
                    logUnknown(logger, catalog, items);
                    buyList.check(catalog, logger);
                },
                1L);

        this.desk = new SaleDesk(
                new SaleDesk.Services(
                        logger, scheduler, messages, core::getMoney, core.getSlotPictures(), Clock.systemDefaultZone()),
                new SalesDatabase(database),
                buyList,
                catalog.buyer().dailyLimit(),
                selling,
                ownGoods);
        listen(new SaleListener(this.desk));
        vega(catalog.buyer().name(), station, pads, selling).moveIn(station, pads);

        ShopTill till = new ShopTill(COUNTER, logger, scheduler, messages, core::getMoney);
        listen(till);
        // The menu asks whether somebody is at the shopkeeper, and she opens the menu
        AtomicReference<ShopMenu> window = new AtomicReference<>();
        Shopkeeper nova = nova(station, pads, enabled, player -> window.get().openAt(player));
        ShopMenu menu = new ShopMenu(
                scheduler,
                messages,
                trade(core, messages),
                core::getMoney,
                catalog.groups(),
                buyList,
                items,
                till,
                new ShopMenu.Rules(enabled, ownGoods, selling, nova::isNear, core.getResourcePackPlayers()::hasPack));
        window.set(menu);
        nova.moveIn(station, pads);
        this.guide = new ShopGuide(
                messages,
                core::getMoney,
                catalog.groups(),
                items,
                features.when(Feature.OWN_GEAR),
                ownGoods,
                nova::stations);

        services.quickMenu()
                .addButton(new MenuButton(
                        messages.text("menu.shop"), ShopCommand.PERMISSION, enabled, Material.EMERALD, menu::open));
        this.command = new SwitchedCommand(new ShopCommand(menu, messages), enabled);
    }

    /** All plugins put their shops there. */
    private static Menus trade(CyberEnteCore core, Messages messages) {
        PluginTab tab = new PluginTab("space", messages.text("settings.plugin.space"), MenuIcon.of(Material.ENDER_EYE));
        MenuArea area = new MenuArea("trade", messages.text("settings.area.trade"), MenuIcon.of(Material.EMERALD));
        return core.getMenus().in(core.getMenuAreas().share(tab, area));
    }

    private Shopkeeper nova(MoonStation station, LandingPads pads, BooleanSupplier enabled, Consumer<Player> onClick) {
        Messages messages = this.services.messages();
        NpcPerson person = new NpcPerson(
                NpcSkin.NOVA,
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
            Consumer<Player> onClick) {
        Shopkeeper keeper = new Shopkeeper(
                this.services.npcs(), this.services.core().getNpcs(), kind, person, places, enabled, onClick);
        listen(keeper);
        return keeper;
    }

    private void listen(Listener listener) {
        this.services.plugin().getServer().getPluginManager().registerEvents(listener, this.services.plugin());
    }

    private static void logUnknown(Logger logger, ShopCatalog catalog, ShopItems items) {
        String unknown = Stream.concat(catalog.groups().stream(), catalog.buyer().groups().stream())
                .flatMap(group -> Stream.concat(
                        Stream.of(group.icon()), group.offers().stream().map(ShopOffer::item)))
                .distinct()
                .filter(item -> !items.isKnown(item))
                .collect(Collectors.joining(", "));
        if (unknown.isEmpty()) return;
        logger.info("Items in " + ShopConfig.FILE_NAME + " that do not exist here and are not shown: " + unknown);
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
