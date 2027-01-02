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
package de.datenente.cyberente.space.storage;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.money.MoneyService;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.features.CreativeFree;
import de.datenente.cyberente.space.storage.Growth.Step;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.logging.Logger;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

/**
 * Sells rows and pages. The key of the payment is in the database before the money goes and until the room is there: if
 * something fails in between, buying it once more ends it and costs nothing.
 */
final class StorageTill {

    private static final String REASON = "space storage";

    private final Logger logger;
    private final TaskScheduler scheduler;
    private final Messages messages;
    private final StorageDatabase database;
    private final Growth growth;
    private final Supplier<Optional<MoneyService>> money;
    private final CreativeFree free;
    private final Set<UUID> buying = ConcurrentHashMap.newKeySet();

    /** @param money empty while the money is switched off */
    StorageTill(
            Logger logger,
            TaskScheduler scheduler,
            Messages messages,
            StorageDatabase database,
            Growth growth,
            Supplier<Optional<MoneyService>> money,
            CreativeFree free) {
        this.logger = logger;
        this.scheduler = scheduler;
        this.messages = messages;
        this.database = database;
        this.growth = growth;
        this.money = money;
        this.free = free;
    }

    /** What can be bought next; empty if there is no more or the money is switched off. */
    Optional<Step> next(Shelf shelf) {
        return this.money.get().isEmpty() ? Optional.empty() : this.growth.next(shelf.sizes());
    }

    /** Empty while the money is switched off. */
    Optional<Component> price(Step step) {
        return this.money.get().map(service -> service.text(step.price()));
    }

    /** @param answer what happened, on the player's thread */
    void buy(Player player, String base, Step step, Consumer<Component> answer) {
        UUID uuid = player.getUniqueId();
        MoneyService service = this.money.get().orElse(null);
        if (service == null) {
            answer.accept(this.messages.text("storage.grow.gone"));
            return;
        }
        if (!this.database.isAvailable() || !service.isAvailable()) {
            answer.accept(this.messages.text("common.database-unavailable"));
            return;
        }
        // Clicked twice
        if (!this.buying.add(uuid)) return;
        boolean isFree = this.free.coins(player);
        this.database
                .startPurchase(uuid, base, step)
                .thenCompose(key -> key.isEmpty()
                        ? CompletableFuture.completedFuture(this.messages.text("storage.grow.gone"))
                        : pay(player.getName(), service, new Order(uuid, base, step, key.get(), isFree)))
                // The money or the room may have arrived or not
                .exceptionally(error -> this.messages.text("storage.grow.failed"))
                .thenAccept(result -> {
                    this.buying.remove(uuid);
                    this.scheduler.runOn(player, () -> answer.accept(result), null);
                });
    }

    private record Order(UUID player, String base, Step step, String key, boolean isFree) {}

    private CompletableFuture<Component> pay(String name, MoneyService service, Order order) {
        Step step = order.step();
        if (order.isFree()) {
            return finish(name, order)
                    .thenApply(ignored -> this.messages.text("storage.grow.free", step.page(), step.slots()));
        }
        return service.withdraw(order.player(), step.price(), REASON, order.key())
                .thenCompose(booking -> {
                    if (!booking.isDone()) {
                        return CompletableFuture.completedFuture(this.messages.text(
                                "storage.buy.not-enough",
                                service.text(step.price()),
                                service.textBoth(booking.balance())));
                    }
                    return finish(name, order)
                            .thenApply(ignored -> this.messages.text(
                                    "storage.grow.done",
                                    step.page(),
                                    step.slots(),
                                    service.textShort(booking.balance())));
                });
    }

    private CompletableFuture<Void> finish(String name, Order order) {
        Step step = order.step();
        return this.database
                .finishPurchase(order.player(), order.base(), step, order.key())
                .thenAccept(ignored -> this.logger.info(name + " bought storage in " + order.base() + ": page "
                        + step.page() + " has " + step.slots() + " slots, for " + (order.isFree() ? 0 : step.price())));
    }
}
