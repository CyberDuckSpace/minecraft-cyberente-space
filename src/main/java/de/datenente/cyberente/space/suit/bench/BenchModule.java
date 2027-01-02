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
package de.datenente.cyberente.space.suit.bench;

import de.datenente.cyberente.menu.MenuArea;
import de.datenente.cyberente.menu.Menus;
import de.datenente.cyberente.menu.SlotPictures;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.battery.gear.Repairs;
import de.datenente.cyberente.space.features.CreativeFree;
import de.datenente.cyberente.space.missions.MissionItem;
import de.datenente.cyberente.space.modes.SpaceMode;
import de.datenente.cyberente.space.ores.OreItem;
import de.datenente.cyberente.space.ores.PlanetOre;
import de.datenente.cyberente.space.shop.ShopTill;
import de.datenente.cyberente.space.suit.SuitItems;
import de.datenente.cyberente.space.suit.modules.ModuleItems;
import de.datenente.cyberente.space.upgrades.Upgradable;
import de.datenente.cyberente.space.upgrades.UpgradeKits;
import de.datenente.cyberente.space.waiting.WaitingRoom;
import de.datenente.cyberente.updater.Version;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import java.util.logging.Logger;
import java.util.stream.Stream;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;

/** Puts the suit bench together: prices, payment, workshop, window and lists. */
public final class BenchModule {

    private final BenchCounter counter;
    private final BenchDesk desk;
    private final BenchMenu menu;
    private final RepairMenu repairMenu;
    private final List<Listener> listeners;

    /** What the bench needs of the plugin. */
    public record Services(
            Logger logger,
            TaskScheduler scheduler,
            Messages messages,
            Menus menus,
            MenuArea area,
            SlotPictures pictures,
            SpaceMode mode,
            Map<PlanetOre, OreItem> ores,
            MissionItem scute,
            Predicate<Player> bedrock,
            Predicate<Player> hasPack,
            Predicate<Version> isInPack,
            Predicate<Block> inStation,
            CreativeFree free) {}

    /**
     * What it works with.
     *
     * @param upgradables all kinds of items it makes better
     * @param repairs of what wears out
     */
    public record Goods(
            SuitPrices prices, SuitItems suits, ModuleItems modules, List<Upgradable> upgradables, Repairs repairs) {}

    /** @param hasWindow whether the window is on; else everybody gets the lists */
    public BenchModule(Services services, Goods goods, BooleanSupplier enabled, BooleanSupplier hasWindow) {
        Messages messages = services.messages();
        ModuleItems modules = goods.modules();
        ShopTill till = new ShopTill(
                BenchCounter.COUNTER,
                services.logger(),
                services.scheduler(),
                messages,
                services.mode(),
                services.free());
        this.counter = new BenchCounter(
                messages,
                goods.prices(),
                services.ores(),
                services.scute(),
                services.mode()::money,
                till,
                services.free());
        BenchTray tray = new BenchTray(new WaitingRoom(services.scheduler()));
        SuitWorkshop workshop = new SuitWorkshop(
                goods.suits(),
                modules,
                new ModuleUpgrades(goods.suits(), modules, goods.prices()),
                tray,
                Stream.concat(goods.upgradables().stream(), Stream.of(goods.repairs()))
                        .toList(),
                services.hasPack());
        BenchSteps steps =
                new BenchSteps(messages, workshop, this.counter, modules, new UpgradeKits(messages), BenchModule::ring);
        BenchRepairs repairs = new BenchRepairs(messages, workshop, this.counter, goods.repairs(), BenchModule::ring);
        BenchAccess access = new BenchAccess(messages, enabled);
        this.menu = new BenchMenu(messages, services.menus(), workshop, steps, repairs, this.counter, modules, access);
        this.repairMenu = new RepairMenu(messages, services.menus(), workshop, repairs, access);
        this.desk = new BenchDesk(
                new BenchDesk.Services(
                        services.logger(),
                        services.scheduler(),
                        messages,
                        services.pictures(),
                        services.area(),
                        services.bedrock(),
                        item -> item.containsEnchantment(Enchantment.VANISHING_CURSE)),
                tray,
                workshop,
                steps,
                repairs,
                new BenchPainter(
                        messages, workshop, this.counter, repairs, modules, services.hasPack(), services.isInPack()),
                access,
                hasWindow);
        this.listeners = List.of(
                till, new BenchWindowListener(this.desk), new BenchListener(this::open, services.inStation(), enabled));
    }

    private static void ring(Player player) {
        player.playSound(player.getLocation(), Sound.BLOCK_SMITHING_TABLE_USE, 0.7f, 1.3f);
    }

    private void open(Player player, Block block) {
        openAt(player, block.getLocation().toCenterLocation());
    }

    /** @param repairs only the repairs of worn devices, else everything */
    public void openAt(Player player, Location bench, boolean repairs) {
        if (!repairs) {
            openAt(player, bench);
            return;
        }
        this.counter.deliver(player);
        this.repairMenu.open(player, bench);
    }

    private void openAt(Player player, Location bench) {
        this.counter.deliver(player);
        if (this.desk.isFor(player)) this.desk.open(player, bench);
        else this.menu.open(player, bench);
    }

    public List<Listener> listeners() {
        return this.listeners;
    }

    /** The switch of the window was used. */
    public void closeAll() {
        this.desk.closeAll();
    }

    /** The server stops: parts on the bench go back. */
    public void close() {
        this.desk.shutdown();
    }
}
