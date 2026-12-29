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
import de.datenente.cyberente.menu.MenuButton;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.quickmenu.QuickMenu;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.features.Features;
import de.datenente.cyberente.space.moon.station.LandingPads;
import de.datenente.cyberente.space.moon.station.MoonStation;
import de.datenente.cyberente.space.npc.StationNpcs;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.logging.Logger;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.bukkit.Material;
import org.bukkit.command.Command;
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

    public ShopModule(Services services, MoonStation station, LandingPads pads) {
        this.services = services;
        CyberEnteCore core = services.core();
        TaskScheduler scheduler = services.scheduler();
        Messages messages = services.messages();
        Logger logger = services.plugin().getLogger();
        BooleanSupplier enabled = services.features().when(Feature.SHOP);

        ShopItems items = new ShopItems(core.getExtraItems());
        List<ShopGroup> groups =
                new ShopConfig(logger).load(services.plugin().getDataFolder().toPath());
        // All plugins have added their items by then
        scheduler.runGlobalLater(() -> logUnknown(logger, groups, items), 1L);

        ShopTill till = new ShopTill(COUNTER, logger, scheduler, messages, core::getMoney);
        listen(till);
        ShopMenu menu = new ShopMenu(
                scheduler,
                messages,
                core::getMoney,
                groups,
                items,
                till,
                enabled,
                core.getResourcePackPlayers()::hasPack);
        services.quickMenu()
                .addButton(new MenuButton(
                        messages.text("menu.shop"), ShopCommand.PERMISSION, enabled, Material.EMERALD, menu::open));

        Shopkeeper keeper = new Shopkeeper(services.npcs(), core.getNpcs(), messages, enabled, menu::open);
        listen(keeper);
        keeper.moveIn(station, pads);
        this.command = new SwitchedCommand(new ShopCommand(menu, messages), enabled);
    }

    private void listen(Listener listener) {
        this.services.plugin().getServer().getPluginManager().registerEvents(listener, this.services.plugin());
    }

    private static void logUnknown(Logger logger, List<ShopGroup> groups, ShopItems items) {
        String unknown = groups.stream()
                .flatMap(group -> Stream.concat(
                        Stream.of(group.icon()), group.offers().stream().map(ShopOffer::item)))
                .distinct()
                .filter(item -> !items.isKnown(item))
                .collect(Collectors.joining(", "));
        if (unknown.isEmpty()) return;
        logger.info("Items in " + ShopConfig.FILE_NAME + " that do not exist here and are not shown: " + unknown);
    }

    /** {@code /shop}. */
    public Command command() {
        return this.command;
    }
}
