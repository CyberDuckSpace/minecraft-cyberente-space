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
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.features.CreativeFree;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.features.Features;
import de.datenente.cyberente.space.flags.FlagModule;
import de.datenente.cyberente.space.lobby.LobbyGenerator;
import de.datenente.cyberente.space.lobby.LobbyPlaces;
import de.datenente.cyberente.space.menus.SpaceMenus;
import de.datenente.cyberente.space.modes.SpaceMode;
import de.datenente.cyberente.space.npc.NpcMarker;
import de.datenente.cyberente.space.npc.NpcPerson;
import de.datenente.cyberente.space.npc.NpcSkin;
import de.datenente.cyberente.space.npc.StationNpcs;
import java.util.function.BooleanSupplier;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;

/** Puts the flag shop together: the window, the payment and Iris in the main station. */
public final class FlagShop {

    static final ShopTill.Counter COUNTER = new ShopTill.Counter(
            "flag_shop",
            new ShopTill.Texts(
                    "shop.no-money",
                    "shop.order.open",
                    "shop.full",
                    "shop.order.kept",
                    "shop.not-enough",
                    "flag-shop.order-full",
                    "shop.bought"));

    private FlagShop() {}

    /** Once, before the first world is loaded. */
    public static void open(
            JavaPlugin plugin,
            CyberEnteCore core,
            TaskScheduler scheduler,
            Messages messages,
            Features features,
            StationNpcs npcs,
            FlagModule flags) {
        BooleanSupplier enabled = features.when(Feature.FLAG_SHOP);
        SpaceMode mode = SpaceMode.of(core);
        ShopTill till = new ShopTill(COUNTER, plugin.getLogger(), scheduler, messages, mode, CreativeFree.of(features));
        FlagShopMenu menu = new FlagShopMenu(
                scheduler,
                messages,
                SpaceMenus.trade(core, messages),
                mode,
                new FlagShopMenu.Goods(flags.designs()::all, flags.designs()::get, flags.item(), flags.prices()),
                till,
                enabled);
        NpcPerson iris = new NpcPerson(
                NpcSkin.IRIS,
                NpcMarker.FLAGS,
                messages.text("flag-shop.npc.name"),
                messages.text("flag-shop.npc.description"),
                player -> messages.text("flag-shop.npc.greeting", player.getName()));
        FlagKeeper keeper = new FlagKeeper(
                new LobbyPlaces(plugin.getLogger(), scheduler), npcs.add(iris, enabled, menu::open), menu);
        npcs.offer(keeper.npc(), core.getNpcs(), FlagKeeper.KIND, keeper);
        features.onChange(Feature.FLAG_SHOP, on -> {
            // Players may have built there in the meantime
            if (on)
                plugin.getServer().getWorlds().stream()
                        .filter(LobbyGenerator::isLobby)
                        .forEach(keeper::moveIn);
        });
        PluginManager events = plugin.getServer().getPluginManager();
        events.registerEvents(till, plugin);
        events.registerEvents(keeper, plugin);
    }
}
