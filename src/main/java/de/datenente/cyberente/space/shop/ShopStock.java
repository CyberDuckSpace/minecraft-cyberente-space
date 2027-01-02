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

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import java.io.IOException;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.bukkit.command.CommandSender;

/** What the shop sells and buys at the moment, and how an admin takes over the prices of an update. */
final class ShopStock {

    private final Logger logger;
    private final TaskScheduler scheduler;
    private final Messages messages;
    private final Path folder;
    private final ShopItems items;
    private final ShopConfig config;
    private final BuyList buyList;
    private final Clock clock;
    private volatile ShopCatalog catalog;

    ShopStock(Logger logger, TaskScheduler scheduler, Messages messages, Path folder, ShopItems items, Clock clock) {
        this.logger = logger;
        this.scheduler = scheduler;
        this.messages = messages;
        this.folder = folder;
        this.items = items;
        this.config = new ShopConfig(logger);
        this.buyList = new BuyList(items);
        this.clock = clock;
        this.catalog = this.config.load(folder);
    }

    List<ShopGroup> groups() {
        return this.catalog.groups();
    }

    ShopCatalog.Buyer buyer() {
        return this.catalog.buyer();
    }

    /** What a player can earn on one day. It follows the prices and what is switched on. */
    long dailyLimit() {
        long dearest = groups().stream()
                .flatMap(group -> this.items.goods(group).stream())
                .mapToLong(goods -> goods.offer().price())
                .max()
                .orElse(0);
        return buyer().dailyLimit().of(dearest);
    }

    BuyList buyList() {
        return this.buyList;
    }

    /** Only once all plugins have added their items and recipes. On the global region. */
    void check() {
        logUnknown();
        this.buyList.check(this.catalog, this.logger);
    }

    private void logUnknown() {
        String unknown = Stream.concat(groups().stream(), buyer().groups().stream())
                .flatMap(group -> Stream.concat(
                        Stream.of(group.icon()), group.offers().stream().map(ShopOffer::item)))
                .distinct()
                .filter(item -> GroupSymbol.of(item).isEmpty() && !this.items.isKnown(item))
                .collect(Collectors.joining(", "));
        if (unknown.isEmpty()) return;
        this.logger.info("Items in " + ShopConfig.FILE_NAME + " that do not exist here and are not shown: " + unknown);
    }

    /** Takes over the bundled file at once. From any thread. */
    void reset(CommandSender sender) {
        this.scheduler.runAsync(() -> {
            try {
                Optional<String> kept = this.config.renew(this.folder, LocalDateTime.now(this.clock));
                ShopCatalog renewed = this.config.load(this.folder);
                this.scheduler.runGlobal(() -> {
                    this.catalog = renewed;
                    check();
                    this.messages.send(sender, "shop.reset.done", kept.orElse("-"));
                });
            } catch (IOException ex) {
                this.logger.log(Level.WARNING, "Could not renew " + ShopConfig.FILE_NAME, ex);
                this.messages.send(sender, "shop.reset.failed");
            }
        });
    }
}
