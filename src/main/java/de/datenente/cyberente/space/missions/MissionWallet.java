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
import de.datenente.cyberente.money.CoinItems;
import de.datenente.cyberente.money.CoinItems.Outcome;
import de.datenente.cyberente.money.MoneyService;
import de.datenente.cyberente.scheduler.TaskScheduler;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.LongConsumer;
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
    private final Supplier<Optional<CoinItems>> coins;

    /**
     * @param money empty while the money is switched off: the points stay and are paid later
     * @param coins empty while there are no items with money: that money goes onto the account as well
     */
    public MissionWallet(
            Logger logger,
            TaskScheduler scheduler,
            Messages messages,
            MissionDatabase database,
            Supplier<Optional<MoneyService>> money,
            Supplier<Optional<CoinItems>> coins) {
        this.logger = logger;
        this.scheduler = scheduler;
        this.messages = messages;
        this.database = database;
        this.money = money;
        this.coins = coins;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent joinEvent) {
        Player player = joinEvent.getPlayer();
        payOut(player.getUniqueId()).thenAccept(paid -> {
            if (paid > 0) tell(player, "mission.paid-later", paid);
        });
        handOutItems(player, amount -> tell(player, "mission.coin-item.later", amount));
    }

    private void tell(Player player, String key, long amount) {
        this.money
                .get()
                .ifPresent(service -> this.scheduler.runOn(
                        player, () -> this.messages.send(player, key, service.format(amount)), () -> {}));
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

    // region Items with money
    /** The item of a last stage as text; empty while there is no money. */
    Optional<Component> itemText(int amount) {
        String key = this.coins.get().isPresent() ? "mission.reward.coin-item" : "mission.reward.coins-more";
        return text(amount).map(sum -> this.messages.text(key, sum));
    }

    /**
     * Gives the player every item that is due, each only once: what does not arrive stays due until the next time. From any
     * thread.
     *
     * @param given gets the amount of each item in the inventory
     */
    CompletableFuture<Void> handOutItems(Player player, LongConsumer given) {
        if (this.money.get().isEmpty()) return CompletableFuture.completedFuture(null);
        UUID uuid = player.getUniqueId();
        return this.database
                .dueCoinItems(uuid)
                .thenCompose(due -> CompletableFuture.allOf(due.stream()
                        .map(reward -> handOut(player, reward, given))
                        .toArray(CompletableFuture[]::new)))
                .exceptionally(error -> {
                    this.logger.warning("The coin items of the missions of " + uuid + " are given at the next join: "
                            + error.getMessage());
                    return null;
                });
    }

    private CompletableFuture<Void> handOut(Player player, CoinReward reward, LongConsumer given) {
        return give(player, reward).thenCompose(outcome -> {
            // The account is full: it stays due
            if (outcome == Outcome.NOT_ENOUGH) return CompletableFuture.completedFuture(null);
            if (outcome == Outcome.ITEM) given.accept(reward.amount());
            if (outcome == Outcome.ACCOUNT) tell(player, "mission.coin-item.account", reward.amount());
            return this.database.finishCoinItem(player.getUniqueId(), reward.key());
        });
    }

    private CompletableFuture<Outcome> give(Player player, CoinReward reward) {
        CoinItems items = this.coins.get().orElse(null);
        if (items != null) return items.give(player, reward.amount(), REASON, reward.key());
        MoneyService service = this.money.get().orElseThrow();
        return service.deposit(player.getUniqueId(), reward.amount(), REASON, reward.key())
                .thenApply(booking -> booking.isDone() ? Outcome.ACCOUNT : Outcome.NOT_ENOUGH);
    }
    // endregion
}
