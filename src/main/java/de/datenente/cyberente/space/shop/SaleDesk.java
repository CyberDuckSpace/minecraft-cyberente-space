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

import de.datenente.cyberente.menu.SlotPictures;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.money.MoneyService;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.waiting.WaitingItems;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import java.util.function.LongSupplier;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryCloseEvent.Reason;
import org.bukkit.inventory.ItemStack;

/**
 * Opens the {@link SaleWindow} and looks after the items in it. They are saved on the player each tick, next to the
 * inventory they came from. When the window closes they go back, and what has no room falls to the ground. Whoever dies loses
 * them with the rest ({@link #died}). Only when the player leaves or the server stops they wait for him.
 * {@link SaleTill} pays.
 */
final class SaleDesk {

    /** What the desk needs. */
    record Services(
            Logger logger,
            TaskScheduler scheduler,
            Messages messages,
            Supplier<Optional<MoneyService>> money,
            SlotPictures pictures,
            Clock clock) {}

    /** As fast as something that a player throws away. */
    private static final double THROW = 0.3;

    private static final int PICKUP_DELAY_TICKS = 40;

    private final Services services;
    private final SalesBook book;
    private final BuyList buyList;
    private final PurchaseList list;
    private final LongSupplier limit;
    private final BooleanSupplier enabled;
    private final BooleanSupplier ownGoods;
    private final OnlineSellers sellers;
    private final SaleTill till;
    private final Map<UUID, SaleWindow> open = new ConcurrentHashMap<>();

    /** What those lose from the window whose death is being decided. */
    private final Map<UUID, List<ItemStack>> dying = new ConcurrentHashMap<>();

    /**
     * @param limit of a player for each day
     * @param ownGoods whether every station buys something else
     */
    SaleDesk(
            Services services,
            SalesBook book,
            BuyList buyList,
            PurchaseList list,
            LongSupplier limit,
            BooleanSupplier enabled,
            BooleanSupplier ownGoods) {
        this.services = services;
        this.book = book;
        this.buyList = buyList;
        this.list = list;
        this.limit = limit;
        this.enabled = enabled;
        this.ownGoods = ownGoods;
        this.sellers = new OnlineSellers(services.scheduler(), services.messages());
        this.till = new SaleTill(
                services.logger(), services.messages(), services.money(), book, this.sellers, limit, this::earned);
    }

    private LocalDate today() {
        return LocalDate.now(this.services.clock());
    }

    private void tell(Player player, String key, Object... values) {
        this.services.messages().send(player, key, values);
    }

    // region Opening
    /**
     * A click on the buyer. On the player's thread.
     *
     * @param station whose goods she buys while every station has its own
     */
    void open(Player player, ShopStation station) {
        open(player, Counter.at(player, this.ownGoods.getAsBoolean() ? station : null));
    }

    private void open(Player player, Counter counter) {
        PlayerSeller seller = this.sellers.of(player);
        boolean isPaying = this.till.goOn(seller);
        int waiting = seller.handBack();
        Optional<String> problem = isPaying ? Optional.of("sell.open") : problem(player);
        if (problem.isPresent()) {
            tell(player, problem.get());
            return;
        }
        // Else more and more would pile up
        if (waiting > 0) {
            tell(player, "sell.waiting", waiting);
            return;
        }
        List<Goods> goods = this.buyList.at(counter);
        if (goods.isEmpty()) {
            tell(player, "sell.nothing");
            return;
        }
        LocalDate today = today();
        this.book.earned(player.getUniqueId(), today).whenComplete((earned, error) -> {
            if (error != null) tell(player, "common.database-unavailable");
            else {
                this.services.scheduler().runOn(player, () -> show(player, counter, goods, today, earned), null);
            }
        });
    }

    /** Why nothing can be sold now. */
    private Optional<String> problem(Player player) {
        if (!player.hasPermission(ShopCommand.PERMISSION)) return Optional.of("common.no-permission");
        if (!this.enabled.getAsBoolean()) return Optional.of("sell.disabled");
        if (!canMoveItems(player)) return Optional.of("sell.creative");
        if (this.services.money().get().isEmpty()) return Optional.of("sell.no-money");
        return this.till.isOpen() ? Optional.empty() : Optional.of("common.database-unavailable");
    }

    /** In creative mode the client makes the items, with the label on them. */
    private static boolean canMoveItems(Player player) {
        return player.getGameMode() == GameMode.SURVIVAL || player.getGameMode() == GameMode.ADVENTURE;
    }

    private void show(Player player, Counter counter, List<Goods> goods, LocalDate day, long earned) {
        if (!canStay(player, counter)) return;
        PlayerSeller seller = this.sellers.of(player);
        SaleWindow window = new SaleWindow(
                this.services.messages(), counter, seller.group(), goods, this.limit.getAsLong(), day, earned);
        // Closes the one before
        this.services.pictures().open(player, window.getInventory(), window.pictures());
        // Another plugin does not want it
        if (!window.isShownTo(player)) return;
        UUID uuid = player.getUniqueId();
        this.open.put(uuid, window);
        watch(player, window);
        this.services
                .scheduler()
                .runOnTimer(
                        player,
                        task -> {
                            if (this.open.get(uuid) == window) watch(player, window);
                            else task.cancel();
                        },
                        null,
                        1,
                        1);
    }

    private boolean canStay(Player player, Counter counter) {
        return this.enabled.getAsBoolean()
                && player.isConnected()
                && !player.isDead()
                && canMoveItems(player)
                && counter.isNear(player);
    }
    // endregion

    // region While it is open
    private void watch(Player player, SaleWindow window) {
        PlayerSeller seller = this.sellers.of(player);
        if (!window.isShownTo(player)) {
            closed(player, window, Reason.UNKNOWN);
        } else if (!canStay(player, window.counter()) || !seller.group().equals(window.group())) {
            player.closeInventory();
        } else {
            window.save(player, seller);
            LocalDate today = today();
            window.label(
                    today,
                    this.services
                            .messages()
                            .shownTo(player, price(window.quote(today).total())));
        }
    }

    /** A click on the button for it. The window closes first, so the player has his things back. On the player's thread. */
    void showList(Player player, SaleWindow window) {
        if (this.open.get(player.getUniqueId()) != window) return;
        // Not while the click is still being worked on
        this.services
                .scheduler()
                .runOn(
                        player,
                        () -> {
                            if (this.open.get(player.getUniqueId()) != window) return;
                            player.closeInventory();
                            this.list.show(player, clicker -> openAgain(clicker, window.counter()));
                        },
                        null);
    }

    /** From the list, which he can have carried away. */
    private void openAgain(Player player, Counter counter) {
        if (counter.isNear(player)) open(player, counter);
        else player.closeInventory();
    }

    private Component price(long total) {
        return this.services.money().get().map(service -> service.text(total)).orElseGet(() -> Component.text(total));
    }

    private void earned(UUID player, LocalDate day, long earned) {
        SaleWindow window = this.open.get(player);
        if (window != null) window.setEarned(day, earned);
    }

    /** A click on the button. On the player's thread. */
    void sell(Player player, SaleWindow window) {
        if (this.open.get(player.getUniqueId()) != window) return;
        PlayerSeller seller = this.sellers.of(player);
        Optional<String> problem = this.till.goOn(seller) ? Optional.of("sell.open") : problem(player);
        if (problem.isPresent()) {
            tell(player, problem.get());
            return;
        }
        LocalDate today = today();
        Quote quote = window.quote(today);
        if (quote.total() == 0) {
            tell(player, quote.isLimited() ? "sell.over-limit" : "sell.window.nothing");
            return;
        }
        ItemStack[] tray = window.tray();
        List<ItemStack> sold = quote.takeFrom(tray);
        window.setTray(tray);
        // The tray without them and the order with them get into the same file
        window.save(player, seller);
        this.till.sell(seller, new SaleOrder(UUID.randomUUID(), today, quote.total(), window.group(), sold));
    }
    // endregion

    // region Closing
    /** The window closes, for whatever reason. On the player's thread. */
    void closed(Player player, SaleWindow window, Reason reason) {
        if (!this.open.remove(player.getUniqueId(), window)) return;
        PlayerSeller seller = this.sellers.of(player);
        window.takeLabelsOff(player.getInventory());
        // While changing the world, isDead() is true for the living as well
        boolean isHere = reason != Reason.DISCONNECT && player.getHealth() > 0;
        // Items must not get into the inventory of other worlds
        if (isHere && seller.group().equals(window.group())) {
            giveBack(player, window.takeAll(player, seller));
        } else {
            window.handOver(player, seller);
            handBack(player, seller);
        }
    }

    /** What has no room falls to the ground in front of the player. */
    private static void giveBack(Player player, List<ItemStack> items) {
        for (ItemStack rest : WaitingItems.addTo(player, items)) {
            Location eyes = player.getEyeLocation();
            player.getWorld().dropItem(eyes, rest, item -> {
                item.setVelocity(eyes.getDirection().multiply(THROW));
                item.setPickupDelay(PICKUP_DELAY_TICKS);
                item.setThrower(player.getUniqueId());
            });
        }
    }

    /**
     * The player dies with the window open: what is in it is lost like his inventory, or stays like it.
     *
     * @param drops of the death, before others look at them
     */
    void died(Player player, boolean keepsInventory, List<ItemStack> drops) {
        SaleWindow window = this.open.remove(player.getUniqueId());
        if (window == null) return;
        List<ItemStack> items = window.takeAll(player, this.sellers.of(player));
        List<ItemStack> lost = keepsInventory ? WaitingItems.addTo(player, items) : items;
        this.dying.put(player.getUniqueId(), lost);
        lost.stream()
                .filter(item -> !item.containsEnchantment(Enchantment.VANISHING_CURSE))
                .forEach(drops::add);
    }

    /** All others have seen the death. Somebody may have saved the player: then his items come back. */
    void survived(Player player, boolean isAlive) {
        List<ItemStack> items = this.dying.remove(player.getUniqueId());
        if (items != null && isAlive) giveBack(player, items);
    }

    private void handBack(Player player, PlayerSeller seller) {
        int waiting = seller.handBack();
        if (waiting > 0 && player.getHealth() > 0) tell(player, "sell.waiting", waiting);
    }

    /** After a join or a respawn: goes on with everything that is not finished. On the player's thread. */
    void welcome(Player player) {
        PlayerSeller seller = this.sellers.of(player);
        // Another window cannot be open yet
        if (!this.open.containsKey(player.getUniqueId())) seller.keepTray();
        this.till.goOn(seller);
        handBack(player, seller);
    }

    /** The server stops: no events and tasks come any more. */
    void shutdown() {
        this.open.forEach((uuid, window) -> {
            Player player = Bukkit.getPlayer(uuid);
            // Else the items are saved on the player and wait for the next join
            if (player == null || !Bukkit.isOwnedByCurrentRegion(player)) return;
            try {
                closed(player, window, Reason.DISCONNECT);
                player.closeInventory();
            } catch (RuntimeException ex) {
                // It is saved on the player since the last tick. Left at the mouse it would come back twice
                player.setItemOnCursor(null);
                this.services.logger().log(Level.WARNING, "The items of " + uuid + " wait for the next join", ex);
            }
        });
    }
    // endregion
}
