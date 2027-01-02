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
import de.datenente.cyberente.modes.PlayModeChangeEvent;
import de.datenente.cyberente.money.Booking;
import de.datenente.cyberente.money.MoneyService;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.features.CreativeFree;
import de.datenente.cyberente.space.modes.SpaceMode;
import de.datenente.cyberente.space.waiting.ThingsBackEvent;
import de.datenente.cyberente.space.waiting.WaitingItems;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import java.util.logging.Logger;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Takes the payment and hands out the items, both or nothing:
 *
 * <ol>
 *   <li>The order is saved on the player ({@link ShopOrder}), with items that are paid besides the money.
 *   <li>The money is taken, at most once for each order.
 *   <li>The items replace the order.
 * </ol>
 *
 * Whatever comes in between (the player leaves or dies, the inventory is full, the database or the server fails), the
 * order is still there afterwards and steps 2 and 3 are done again: at the next join or respawn, when the shop is opened,
 * and every {@link #TRY_AGAIN_TICKS} while the database is down. Every {@link Counter} has orders of its own.
 */
public final class ShopTill implements Listener {

    static final long TRY_AGAIN_TICKS = 30 * 20;

    /**
     * Where something is sold.
     *
     * @param id for its orders and bookings
     */
    public record Counter(String id, Texts texts) {

        NamespacedKey order() {
            return SpaceKeys.of(this.id + "_order");
        }

        String reason() {
            return "space " + this.id;
        }

        String bookingKey(ShopOrder order, UUID player) {
            return "space:" + this.id + ":" + order.id() + ":" + player;
        }
    }

    /**
     * Keys of the messages. Those about the money get price and balance, {@code bought} amount, item, price and balance.
     *
     * @param open the last order is still being paid
     * @param full there is no room, nothing was paid
     * @param kept the database failed, the order goes on later
     * @param paidButFull there is no room for something that is paid
     */
    public record Texts(
            String noMoney,
            String open,
            String full,
            String kept,
            String notEnough,
            String paidButFull,
            String bought) {}

    /** Gets the player and what happened, on the player's thread. */
    @FunctionalInterface
    public interface Answer {
        void accept(Player player, Component text, boolean isDelivered);
    }

    /**
     * Where something bought gets to instead of the inventory, for example into an item: then no room is needed. On the
     * player's thread, in the same step in which the order ends.
     */
    @FunctionalInterface
    public interface Destination {

        /** For everything that is just handed out. */
        Destination INVENTORY = player -> false;

        /** @return whether it is there now; if not, it gets into the inventory as soon as there is room */
        boolean takes(Player player);
    }

    private final Counter counter;
    private final Logger logger;
    private final TaskScheduler scheduler;
    private final Messages messages;
    private final SpaceMode mode;
    private final CreativeFree free;

    /** Orders that are being paid. */
    private final Set<UUID> paying = ConcurrentHashMap.newKeySet();

    /** Of the open order of each player: it can go on with another click before the first one has ended it. */
    private final Map<UUID, Destination> destinations = new ConcurrentHashMap<>();

    public ShopTill(
            Counter counter,
            Logger logger,
            TaskScheduler scheduler,
            Messages messages,
            SpaceMode mode,
            CreativeFree free) {
        this.counter = counter;
        this.logger = logger;
        this.scheduler = scheduler;
        this.messages = messages;
        this.mode = mode;
        this.free = free;
    }

    /** Only for money. */
    void buy(Player player, ItemStack item, int amount, long price, Answer answer) {
        buy(player, item, amount, price, () -> Optional.of(List.of()), Destination.INVENTORY, answer);
    }

    /**
     * On the player's thread.
     *
     * @param item one of it
     * @param price for all of it
     * @param handIn takes what is paid besides the money out of the inventory; empty if something is missing
     * @param destination where it gets to. After the player has left it is the inventory
     */
    public void buy(
            Player player,
            ItemStack item,
            int amount,
            long price,
            Supplier<Optional<List<ItemStack>>> handIn,
            Destination destination,
            Answer answer) {
        Texts texts = this.counter.texts();
        Optional<MoneyService> service = this.mode.money();
        if (service.isEmpty()) {
            answer.accept(player, this.messages.text(texts.noMoney()), false);
        } else if (!service.get().isAvailable()) {
            answer.accept(player, this.messages.text("common.database-unavailable"), false);
        } else if (deliver(player)) {
            answer.accept(player, this.messages.text(texts.open()), false);
        } else if (destination == Destination.INVENTORY && !hasRoom(player, item, amount)) {
            answer.accept(player, this.messages.text(texts.full()), false);
        } else {
            Optional<List<ItemStack>> handedIn = handIn.get();
            if (handedIn.isEmpty()) return;
            if (isFree(player)) {
                giveAway(player, item, amount, destination, answer);
                return;
            }
            ShopOrder order = new ShopOrder(UUID.randomUUID(), item.asOne(), amount, price, handedIn.get());
            this.destinations.put(player.getUniqueId(), destination);
            order.save(player, this.counter.order());
            // Must be on the disk before the money is gone
            WaitingItems.save(player);
            pay(player, service.get(), order, answer);
        }
    }

    /** In creative mode, with the switch for it. */
    public boolean isFree(Player player) {
        return this.free.coins(player);
    }

    private void giveAway(Player player, ItemStack item, int amount, Destination destination, Answer answer) {
        if (!destination.takes(player)) put(player, item, amount);
        WaitingItems.save(player);
        answer.accept(player, this.messages.text("creative.free", item.effectiveName()), true);
    }

    private static void put(Player player, ItemStack item, int amount) {
        for (ItemStack stack : ExtraItems.stacks(item, amount))
            player.getInventory().addItem(stack);
    }

    // region Orders
    /** Goes on with an order that is still open; false if there is none. On the player's thread. */
    public boolean deliver(Player player) {
        ShopOrder order = ShopOrder.of(player, this.counter.order());
        if (order == null || !this.mode.hasTrade(player)) return false;
        Answer tell = (buyer, text, isDelivered) -> buyer.sendMessage(text);
        this.mode.money().ifPresent(service -> pay(player, service, order, tell));
        return true;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        deliver(event.getPlayer());
    }

    /** It waits while the player is in a minigame: the goods belong into the inventory of Space. */
    @EventHandler
    public void onChangedMode(PlayModeChangeEvent event) {
        deliver(event.getPlayer());
    }

    /** He had others in the meantime, see {@link SpaceMode#hasTrade(Player)}. */
    @EventHandler
    public void onThingsBack(ThingsBackEvent event) {
        deliver(event.getPlayer());
    }

    /** The dead get nothing: it would be gone after the respawn. */
    @EventHandler
    public void onRespawn(PlayerPostRespawnEvent event) {
        deliver(event.getPlayer());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        this.destinations.remove(event.getPlayer().getUniqueId());
    }

    private void pay(Player player, MoneyService service, ShopOrder order, Answer answer) {
        // One try at a time: a failed one must not end the order while another one pays for it
        if (!this.paying.add(order.id())) return;
        UUID buyer = player.getUniqueId();
        service.withdraw(buyer, order.price(), this.counter.reason(), this.counter.bookingKey(order, buyer))
                .whenComplete((booking, error) -> {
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
    private void settle(Player player, MoneyService service, UUID id, @Nullable Booking booking, Answer answer) {
        Texts texts = this.counter.texts();
        ShopOrder order = ShopOrder.of(player, this.counter.order());
        if (order == null || !order.id().equals(id) || this.paying.contains(id)) return;
        if (booking == null) {
            answer.accept(player, this.messages.text(texts.kept()), false);
            this.scheduler.runOnLater(player, () -> deliver(player), null, TRY_AGAIN_TICKS);
        } else if (!booking.isDone()) {
            ShopOrder.clear(player, this.counter.order());
            this.destinations.remove(player.getUniqueId());
            giveBack(player, order.handedIn());
            answer.accept(
                    player,
                    this.messages.shownTo(
                            player,
                            this.messages.text(
                                    texts.notEnough(),
                                    service.text(order.price()),
                                    service.textBoth(booking.balance()))),
                    false);
        } else if (!player.isDead() && this.mode.hasTrade(player)) {
            handOut(player, service, order, booking, answer);
        }
    }

    private void handOut(Player player, MoneyService service, ShopOrder order, Booking booking, Answer answer) {
        boolean isInPlace = this.destinations
                .getOrDefault(player.getUniqueId(), Destination.INVENTORY)
                .takes(player);
        if (!isInPlace && !hasRoom(player, order.item(), order.amount())) {
            answer.accept(player, this.messages.text(this.counter.texts().paidButFull()), false);
            return;
        }
        ShopOrder.clear(player, this.counter.order());
        this.destinations.remove(player.getUniqueId());
        if (!isInPlace) put(player, order.item(), order.amount());
        // Now, or a crash would bring the order back although the items may be somewhere in the world already
        WaitingItems.save(player);
        this.logger.info(player.getName() + " bought " + order.amount() + " "
                + order.item().getType().getKey().getKey() + " for " + order.price());
        answer.accept(
                player,
                this.messages.shownTo(
                        player,
                        this.messages.text(
                                this.counter.texts().bought(),
                                order.amount(),
                                order.item().effectiveName(),
                                service.text(order.price()),
                                service.textShort(booking.balance()))),
                true);
    }

    /** Somebody else could have filled the inventory in the meantime: then it lies at the player's feet. */
    private static void giveBack(Player player, List<ItemStack> items) {
        if (items.isEmpty()) return;
        // Of the dead the inventory is gone
        List<ItemStack> rest = player.isDead() ? items : WaitingItems.addTo(player, items);
        rest.forEach(item -> player.getWorld().dropItem(player.getLocation(), item));
        // As when it is handed out: the order is gone, so the items must be in the file
        WaitingItems.save(player);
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
