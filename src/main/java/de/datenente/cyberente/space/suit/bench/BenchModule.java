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

import de.datenente.cyberente.menu.MenuDialogs;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.money.MoneyService;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.ores.OreItem;
import de.datenente.cyberente.space.ores.PlanetOre;
import de.datenente.cyberente.space.shop.ShopTill;
import de.datenente.cyberente.space.suit.SuitItems;
import de.datenente.cyberente.space.suit.modules.ModuleItems;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.logging.Logger;
import org.bukkit.block.Block;
import org.bukkit.event.Listener;

/** Puts the suit bench together: prices, payment, workshop and menu. */
public final class BenchModule {

    private final List<Listener> listeners;

    /** What the bench needs of the plugin. */
    public record Services(
            Logger logger,
            TaskScheduler scheduler,
            Messages messages,
            Supplier<Optional<MoneyService>> money,
            Map<PlanetOre, OreItem> ores) {}

    public BenchModule(
            Services services,
            SuitPrices prices,
            SuitItems suits,
            ModuleItems modules,
            Predicate<Block> inStation,
            BooleanSupplier enabled) {
        Messages messages = services.messages();
        ShopTill till =
                new ShopTill(BenchCounter.COUNTER, services.logger(), services.scheduler(), messages, services.money());
        BenchCounter counter = new BenchCounter(messages, prices, modules, services.ores(), services.money(), till);
        BenchMenu menu = new BenchMenu(
                messages,
                new MenuDialogs(services.scheduler(), messages),
                new SuitWorkshop(suits, modules),
                counter,
                modules,
                enabled);
        this.listeners = List.of(till, new BenchListener(menu, inStation, enabled));
    }

    public List<Listener> listeners() {
        return this.listeners;
    }
}
