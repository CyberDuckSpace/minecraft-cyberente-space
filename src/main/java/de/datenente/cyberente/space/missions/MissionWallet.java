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
package de.datenente.cyberente.space.missions;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.money.MoneyService;
import de.datenente.cyberente.scheduler.TaskScheduler;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
import java.util.logging.Logger;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

/**
 * Pays the points of finished missions out as money, one for one. What could not be paid follows when the player joins
 * again; that is also how the points from the time before the money are changed.
 */
public final class MissionWallet implements Listener {

    private static final String REASON = "space missions";

    private final Logger logger;
    private final TaskScheduler scheduler;
    private final Messages messages;
    private final MissionDatabase database;
    private final Supplier<Optional<MoneyService>> money;

    /** @param money empty while the money is switched off: the points stay and are paid later */
    public MissionWallet(
            Logger logger,
            TaskScheduler scheduler,
            Messages messages,
            MissionDatabase database,
            Supplier<Optional<MoneyService>> money) {
        this.logger = logger;
        this.scheduler = scheduler;
        this.messages = messages;
        this.database = database;
        this.money = money;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent joinEvent) {
        Player player = joinEvent.getPlayer();
        payOut(player.getUniqueId()).thenAccept(paid -> {
            if (paid == 0) return;
            this.money
                    .get()
                    .ifPresent(service -> this.scheduler.runOn(
                            player,
                            () -> this.messages.send(player, "mission.paid-later", service.format(paid)),
                            () -> {}));
        });
    }

    /** The amount as text; empty while there is no money. */
    Optional<Component> text(int points) {
        return this.money.get().map(service -> Component.text(service.format(points)));
    }

    /** Pays everything that is due; the answer is the amount, 0 if there was nothing or it did not work. */
    CompletableFuture<Long> payOut(UUID player) {
        Optional<MoneyService> service = this.money.get();
        if (service.isEmpty()) return CompletableFuture.completedFuture(0L);
        return this.database
                .duePayment(player)
                .thenCompose(due -> due.map(payment -> pay(service.get(), player, payment))
                        .orElseGet(() -> CompletableFuture.completedFuture(0L)))
                .exceptionally(error -> {
                    this.logger.warning(
                            "The mission money of " + player + " is paid at the next join: " + error.getMessage());
                    return 0L;
                });
    }

    private CompletableFuture<Long> pay(MoneyService service, UUID player, SQLPoints.Payment payment) {
        return service.deposit(player, payment.amount(), REASON, payment.key()).thenCompose(booking -> {
            // The account is full: it stays due
            if (!booking.isDone()) return CompletableFuture.completedFuture(0L);
            return this.database.finishPayment(player, payment.key()).thenApply(done -> payment.amount());
        });
    }
}
