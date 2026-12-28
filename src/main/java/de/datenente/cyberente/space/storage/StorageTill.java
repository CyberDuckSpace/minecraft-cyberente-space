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
import java.util.Optional;
import java.util.OptionalLong;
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
 * Sells compartments. The key of the payment is in the database before the money goes and until the compartment is there: if
 * something fails in between, buying it once more ends it and costs nothing.
 */
final class StorageTill {

    private static final String REASON = "space storage";

    private final Logger logger;
    private final TaskScheduler scheduler;
    private final Messages messages;
    private final StorageDatabase database;
    private final StorageConfig config;
    private final Supplier<Optional<MoneyService>> money;
    private final Set<UUID> buying = ConcurrentHashMap.newKeySet();

    /** @param money empty while the money is switched off */
    StorageTill(
            Logger logger,
            TaskScheduler scheduler,
            Messages messages,
            StorageDatabase database,
            StorageConfig config,
            Supplier<Optional<MoneyService>> money) {
        this.logger = logger;
        this.scheduler = scheduler;
        this.messages = messages;
        this.database = database;
        this.config = config;
        this.money = money;
    }

    /** What it costs; empty if it cannot be bought here. */
    Optional<String> price(int number) {
        OptionalLong price = this.config.price(number);
        if (price.isEmpty()) return Optional.empty();
        return this.money.get().map(service -> service.format(price.getAsLong()));
    }

    /** @param answer what happened, on the player's thread */
    void buy(Player player, Compartment wanted, Consumer<Component> answer) {
        OptionalLong price = this.config.price(wanted.number());
        MoneyService service = this.money.get().orElse(null);
        if (service == null || price.isEmpty()) {
            answer.accept(this.messages.text("storage.buy.gone"));
            return;
        }
        if (!this.database.isAvailable() || !service.isAvailable()) {
            answer.accept(this.messages.text("common.database-unavailable"));
            return;
        }
        // Clicked twice
        if (!this.buying.add(wanted.player())) return;
        this.database
                .startPurchase(wanted)
                .thenCompose(key -> key.isEmpty()
                        ? CompletableFuture.completedFuture(this.messages.text("storage.buy.gone"))
                        : pay(player.getName(), service, wanted, price.getAsLong(), key.get()))
                // The money or the compartment may have arrived or not
                .exceptionally(error -> this.messages.text("storage.buy.failed"))
                .thenAccept(result -> {
                    this.buying.remove(wanted.player());
                    this.scheduler.runOn(player, () -> answer.accept(result), null);
                });
    }

    private CompletableFuture<Component> pay(
            String name, MoneyService service, Compartment wanted, long price, String key) {
        return service.withdraw(wanted.player(), price, REASON, key).thenCompose(booking -> {
            if (!booking.isDone()) {
                return CompletableFuture.completedFuture(this.messages.text(
                        "storage.buy.not-enough", service.format(price), service.formatBoth(booking.balance())));
            }
            return this.database.finishPurchase(wanted, key).thenApply(ignored -> {
                this.logger.info(
                        name + " bought compartment " + wanted.number() + " of " + wanted.base() + " for " + price);
                return this.messages.text("storage.buy.done", wanted.number(), service.formatShort(booking.balance()));
            });
        });
    }
}
