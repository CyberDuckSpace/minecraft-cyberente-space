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
package de.datenente.cyberente.space.town.workshop;

import de.datenente.cyberente.core.CyberEnteCore;
import de.datenente.cyberente.menu.MenuIcon;
import de.datenente.cyberente.menu.Menus;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.features.CreativeFree;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.features.Features;
import de.datenente.cyberente.space.modes.SpaceMode;
import de.datenente.cyberente.space.shop.ShopTill;
import de.datenente.cyberente.space.suit.bench.BenchBlock;
import de.datenente.cyberente.space.town.goods.TownGoods;
import de.datenente.cyberente.space.town.inventions.Invention;
import de.datenente.cyberente.space.town.inventions.InventionItems;
import de.datenente.cyberente.space.town.workshop.WorkshopMenu.Service;
import de.datenente.cyberente.space.vehicles.VehiclePaint;
import java.util.List;
import java.util.function.Consumer;
import java.util.logging.Logger;
import java.util.stream.Stream;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;

/**
 * The workshop of Professor Zahnrad: upgrade bench, repairs, paint and inventions. Bench and repairs are the ones of all
 * stations.
 */
public final class WorkshopModule {

    /** With any of these there is something to paint. */
    private static final List<Feature> VEHICLES =
            List.of(Feature.CARS, Feature.ARMORED_CAR, Feature.BOATS, Feature.UFO, Feature.SHIPS, Feature.PLANES);

    private final WorkshopMenu menu;
    private final ShopTill till;

    /** What it needs of the plugins. */
    public record Services(
            CyberEnteCore core, Logger logger, TaskScheduler scheduler, Messages messages, Features features) {}

    /**
     * What it works with.
     *
     * @param bench opens the upgrade bench
     * @param repairs opens the repairs of worn devices
     */
    public record Offers(
            Consumer<Player> bench,
            Consumer<Player> repairs,
            VehiclePaint paint,
            TownGoods goods,
            InventionItems inventions) {}

    public WorkshopModule(Services services, Offers offers) {
        Messages messages = services.messages();
        Features features = services.features();
        Menus menus = services.core().getMenus();
        SpaceMode mode = SpaceMode.of(services.core());
        CreativeFree free = CreativeFree.of(features);
        this.till = new ShopTill(PaintShop.COUNTER, services.logger(), services.scheduler(), messages, mode, free);
        PaintShop paint = new PaintShop(messages, offers.paint(), mode::money, this.till);
        PaintMenu paintMenu = new PaintMenu(messages, menus, paint);
        InventionBench inventions = new InventionBench(messages, offers.goods(), offers.inventions(), free);
        InventionMenu inventionMenu = new InventionMenu(messages, menus, inventions);
        this.menu = new WorkshopMenu(
                messages,
                menus,
                messages.text("town.resident.zahnrad.name"),
                features.when(Feature.DUCK_TOWN),
                List.of(
                        new Service(
                                "town.workshop.bench",
                                MenuIcon.of(BenchBlock.item(messages)),
                                features.when(Feature.SUIT_MODULES),
                                (player, desk) -> offers.bench().accept(player)),
                        new Service(
                                "town.workshop.repair",
                                MenuIcon.of(Material.ANVIL),
                                features.when(Feature.BATTERY),
                                (player, desk) -> offers.repairs().accept(player)),
                        new Service(
                                "town.workshop.paint",
                                MenuIcon.of(Material.BRUSH),
                                () -> paint.isOpen() && VEHICLES.stream().anyMatch(features::isOn),
                                paintMenu::open),
                        new Service(
                                "town.workshop.build",
                                MenuIcon.of(offers.inventions().create(Invention.WIND_UP_DUCKLING)),
                                inventions::isOpen,
                                inventionMenu::open)));
    }

    /** Somebody clicks the professor. @return false if he has nothing to offer: then he only says something */
    public boolean visit(Player player) {
        return this.menu.visit(player);
    }

    public Stream<Listener> listeners() {
        return Stream.of(this.till);
    }
}
