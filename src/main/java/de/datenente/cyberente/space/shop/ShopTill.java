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

import com.destroystokyo.paper.event.player.PlayerPostRespawnEvent;
import de.datenente.cyberente.items.ExtraItems;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.money.Booking;
import de.datenente.cyberente.money.MoneyService;
import de.datenente.cyberente.scheduler.TaskScheduler;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import java.util.function.Supplier;
import java.util.logging.Logger;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Takes the money and hands out the items, both or nothing:
 *
 * <ol>
 *   <li>The order is saved on the player ({@link ShopOrder}).
 *   <li>The money is taken, at most once for each order.
 *   <li>The items replace the order.
 * </ol>
 *
 * Whatever comes in between (the player leaves or dies, the inventory is full, the database or the server fails), the
 * order is still there afterwards and steps 2 and 3 are done again: at the next join or respawn, when the shop is opened,
 * and every {@link #TRY_AGAIN_TICKS} while the database is down.
 */
final class ShopTill implements Listener {

    private static final String REASON = "space shop";

    static final long TRY_AGAIN_TICKS = 30 * 20;

    private final Logger logger;
    private final TaskScheduler scheduler;
    private final Messages messages;
    private final Supplier<Optional<MoneyService>> money;

    /** Orders that are being paid. */
    private final Set<UUID> paying = ConcurrentHashMap.newKeySet();

    /** @param money empty while the money is switched off */
    ShopTill(Logger logger, TaskScheduler scheduler, Messages messages, Supplier<Optional<MoneyService>> money) {
        this.logger = logger;
        this.scheduler = scheduler;
        this.messages = messages;
        this.money = money;
    }

    /**
     * On the player's thread.
     *
     * @param item one of it
     * @param price for all of it
     * @param answer gets the player and what happened, on the player's thread
     */
    void buy(Player player, ItemStack item, int amount, long price, BiConsumer<Player, Component> answer) {
        Optional<MoneyService> service = this.money.get();
        if (service.isEmpty()) {
            answer.accept(player, this.messages.text("shop.no-money"));
        } else if (!service.get().isAvailable()) {
            answer.accept(player, this.messages.text("common.database-unavailable"));
        } else if (deliver(player)) {
            answer.accept(player, this.messages.text("shop.order.open"));
        } else if (!hasRoom(player, item, amount)) {
            answer.accept(player, this.messages.text("shop.full"));
        } else {
            ShopOrder order = new ShopOrder(UUID.randomUUID(), item.asOne(), amount, price);
            order.save(player);
            // Must be on the disk before the money is gone
            player.saveData();
            pay(player, service.get(), order, answer);
        }
    }

    // region Orders
    /** Goes on with an order that is still open; false if there is none. On the player's thread. */
    boolean deliver(Player player) {
        ShopOrder order = ShopOrder.of(player);
        if (order == null) return false;
        this.money.get().ifPresent(service -> pay(player, service, order, Player::sendMessage));
        return true;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        deliver(event.getPlayer());
    }

    /** The dead get nothing: it would be gone after the respawn. */
    @EventHandler
    public void onRespawn(PlayerPostRespawnEvent event) {
        deliver(event.getPlayer());
    }

    private void pay(Player player, MoneyService service, ShopOrder order, BiConsumer<Player, Component> answer) {
        // One try at a time: a failed one must not end the order while another one pays for it
        if (!this.paying.add(order.id())) return;
        UUID buyer = player.getUniqueId();
        service.withdraw(buyer, order.price(), REASON, order.bookingKey(buyer)).whenComplete((booking, error) -> {
            this.paying.remove(order.id());
            // The player may be back with a new body
            this.scheduler.runGlobal(() -> {
                Player here = Bukkit.getPlayer(buyer);
                if (here == null) return;
                this.scheduler.runOn(here, () -> settle(here, service, order.id(), booking, answer), null);
            });
        });
    }

    /** @param booking null if the database failed: the money may be taken or not */
    private void settle(
            Player player,
            MoneyService service,
            UUID id,
            @Nullable Booking booking,
            BiConsumer<Player, Component> answer) {
        ShopOrder order = ShopOrder.of(player);
        if (order == null || !order.id().equals(id) || this.paying.contains(id)) return;
        if (booking == null) {
            answer.accept(player, this.messages.text("shop.order.kept"));
            this.scheduler.runOnLater(player, () -> deliver(player), null, TRY_AGAIN_TICKS);
        } else if (!booking.isDone()) {
            ShopOrder.clear(player);
            answer.accept(
                    player,
                    this.messages.text(
                            "shop.not-enough", service.format(order.price()), service.formatBoth(booking.balance())));
        } else if (!player.isDead()) {
            handOut(player, service, order, booking, answer);
        }
    }

    private void handOut(
            Player player,
            MoneyService service,
            ShopOrder order,
            Booking booking,
            BiConsumer<Player, Component> answer) {
        if (!hasRoom(player, order.item(), order.amount())) {
            answer.accept(player, this.messages.text("shop.order.full"));
            return;
        }
        ShopOrder.clear(player);
        for (ItemStack stack : ExtraItems.stacks(order.item(), order.amount())) {
            player.getInventory().addItem(stack);
        }
        // Now, or a crash would bring the order back although the items may be somewhere in the world already
        player.saveData();
        this.logger.info(player.getName() + " bought " + order.amount() + " "
                + order.item().getType().getKey().getKey() + " for " + order.price());
        answer.accept(
                player,
                this.messages.text(
                        "shop.bought",
                        order.amount(),
                        order.item().effectiveName(),
                        service.format(order.price()),
                        service.formatShort(booking.balance())));
    }
    // endregion

    // region Room
    private static boolean hasRoom(Player player, ItemStack item, int amount) {
        return hasRoom(player.getInventory().getStorageContents(), item, amount);
    }

    static boolean hasRoom(@Nullable ItemStack[] slots, ItemStack item, int amount) {
        int room = 0;
        for (ItemStack slot : slots) {
            if (slot == null || slot.isEmpty()) room += item.getMaxStackSize();
            else if (slot.isSimilar(item)) room += Math.max(0, slot.getMaxStackSize() - slot.getAmount());
        }
        return room >= amount;
    }
    // endregion
}
