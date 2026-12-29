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
package de.datenente.cyberente.space.stationchest;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.missions.gear.GearSweep;
import de.datenente.cyberente.space.stationchest.ChestOrder.Kind;
import de.datenente.cyberente.space.storage.ChestClicks;
import de.datenente.cyberente.space.storage.ChestSound;
import de.datenente.cyberente.space.storage.StoredItems;
import de.datenente.cyberente.space.waiting.WaitingRoom;
import de.datenente.cyberente.utils.hibernate.HibernateDatabase;
import java.time.Duration;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Shows the chest of a station to many players at once and turns their clicks into orders ({@link ChestTrades}). Whoever is
 * on this server sees a change right away, those on other servers within {@link #PERIOD}.
 */
final class ChestDesk implements ChestTrades.Traders {

    private static final Duration PERIOD = Duration.ofSeconds(1);

    private static final long WATCH_TICKS = 10;

    /** As for the auction house: a page of the largest items still fits into one answer of the database. */
    private static final int MAX_BYTES = 100_000;

    private final TaskScheduler scheduler;
    private final Messages messages;
    private final ChestDatabase database;
    private final BooleanSupplier enabled;
    private final WaitingRoom room;
    private final ChestTrades trades;
    private final Map<UUID, ChestWindow> open = new ConcurrentHashMap<>();

    /** Pages the database is being asked about. */
    private final Set<PageKey> asking = ConcurrentHashMap.newKeySet();

    ChestDesk(TaskScheduler scheduler, Messages messages, ChestDatabase database, BooleanSupplier enabled) {
        this.scheduler = scheduler;
        this.messages = messages;
        this.database = database;
        this.enabled = enabled;
        this.room = new WaitingRoom(scheduler);
        this.trades = new ChestTrades(database, this, this::update);
    }

    void start() {
        this.scheduler.runAsyncTimer(task -> lookForNews(), PERIOD, PERIOD);
    }

    // region Players
    private PlayerTrader trader(Player player) {
        return new PlayerTrader(player, this.room.of(player), this.messages);
    }

    @Override
    public void visit(UUID player, long ticks, Consumer<Trader> work) {
        this.room.visit(player, ticks, here -> work.accept(trader(here)));
    }

    /** After a join or a respawn: goes on with what is not finished. Also while the chest is switched off. */
    void welcome(Player player) {
        PlayerTrader trader = trader(player);
        this.trades.goOn(trader);
        trader.handBack();
    }

    boolean canReach(Player player, Location place) {
        return this.enabled.getAsBoolean() && ChestClicks.canReach(player, place);
    }
    // endregion

    // region Opening
    /** On the player's thread. */
    void open(Player player, PageKey page, Component title, Location place) {
        this.database.view(page).whenComplete((view, error) -> {
            if (error != null) {
                boolean isUnreadable = HibernateDatabase.unwrap(error) instanceof StoredItems.UnreadableException;
                this.messages.send(player, isUnreadable ? "station-chest.unreadable" : "common.database-unavailable");
            } else {
                view.ifPresent(now -> this.scheduler.runOn(
                        player, () -> show(player, new ChestWindow(page, now, title, place)), null));
            }
        });
    }

    private void show(Player player, ChestWindow window) {
        if (!player.isConnected() || !canReach(player, window.place())) return;
        // Closes the one before
        player.openInventory(window.getInventory());
        // Another plugin does not want it
        if (!window.isShownTo(player)) return;
        UUID uuid = player.getUniqueId();
        this.open.put(uuid, window);
        ChestSound.at(window.place()).open(player);
        this.scheduler.runOnTimer(
                player,
                task -> {
                    if (this.open.get(uuid) != window) task.cancel();
                    else if (!canReach(player, window.place())) player.closeInventory();
                },
                () -> this.open.remove(uuid, window),
                WATCH_TICKS,
                WATCH_TICKS);
    }

    void closed(Player player, ChestWindow window) {
        if (this.open.remove(player.getUniqueId(), window)) {
            ChestSound.at(window.place()).close(player);
        }
    }

    /** The clicks are no longer stopped after this. */
    void shutdown() {
        this.open.forEach((uuid, window) -> {
            window.empty();
            Player player = Bukkit.getPlayer(uuid);
            if (player != null && Bukkit.isOwnedByCurrentRegion(player)) player.closeInventory();
        });
        this.open.clear();
    }
    // endregion

    // region News
    /** From any thread. */
    private void update(PageKey page, ChestView now) {
        this.open.forEach((uuid, window) -> {
            if (!window.page().equals(page)) return;
            Player player = Bukkit.getPlayer(uuid);
            if (player != null) this.scheduler.runOn(player, () -> update(player, window, now), null);
        });
    }

    private void update(Player player, ChestWindow window, ChestView now) {
        if (this.open.get(player.getUniqueId()) != window || !window.isOlderThan(now)) return;
        if (window.fits(now)) window.show(now);
        else show(player, window.grown(now));
    }

    /** Asks only for pages somebody looks at. */
    private void lookForNews() {
        if (!this.database.isAvailable()) return;
        this.open.values().stream().map(ChestWindow::page).distinct().forEach(page -> {
            if (!this.asking.add(page)) return;
            long known = this.open.values().stream()
                    .filter(window -> window.page().equals(page))
                    .mapToLong(ChestWindow::version)
                    .min()
                    .orElse(Long.MAX_VALUE);
            this.database.newer(page, known).whenComplete((view, error) -> {
                this.asking.remove(page);
                if (error == null) view.ifPresent(now -> update(page, now));
            });
        });
    }
    // endregion

    // region Clicks
    /**
     * Takes a stack out or puts one in. On the player's thread.
     *
     * @param isOwn whether the slot is one of the inventory of the player
     * @param isPart only half of a stack in the chest, or one of the own items
     */
    void click(Player player, ChestWindow window, int slot, boolean isOwn, boolean isPart) {
        if (this.open.get(player.getUniqueId()) != window || !canReach(player, window.place())) return;
        PlayerTrader trader = trader(player);
        // One after the other
        if (this.trades.goOn(trader)) return;
        if (!this.database.isAvailable()) {
            this.messages.send(player, "common.database-unavailable");
            return;
        }
        if (isOwn) put(player, trader, window.page(), slot, isPart);
        else take(player, trader, window, slot, isPart);
    }

    private void put(Player player, PlayerTrader trader, PageKey page, int slot, boolean isOne) {
        ItemStack stack = StoredItems.orNull(player.getInventory().getItem(slot));
        if (stack == null) return;
        Optional<String> problem = problem(stack);
        if (problem.isPresent()) {
            this.messages.send(player, problem.get());
            return;
        }
        int amount = isOne ? 1 : stack.getAmount();
        ItemStack item = stack.asQuantity(amount);
        int left = stack.getAmount() - amount;
        player.getInventory().setItem(slot, left == 0 ? null : stack.asQuantity(left));
        this.trades.trade(trader, new ChestOrder(UUID.randomUUID(), trader.group(), page, Kind.PUT, 0, item));
    }

    /** Why others must not have it. */
    private static Optional<String> problem(ItemStack item) {
        if (GearSweep.without(item, run -> true) != item) return Optional.of("station-chest.gear");
        boolean isLarge = StoredItems.write(new ItemStack[] {item}).length > MAX_BYTES;
        return isLarge ? Optional.of("station-chest.too-big") : Optional.empty();
    }

    private void take(Player player, PlayerTrader trader, ChestWindow window, int slot, boolean isHalf) {
        @Nullable ItemStack item = window.item(slot);
        if (item == null) return;
        int wanted = isHalf ? (item.getAmount() + 1) / 2 : item.getAmount();
        int amount = Math.min(wanted, Room.in(player.getInventory().getStorageContents(), item));
        if (amount == 0) {
            this.messages.send(player, "station-chest.no-room");
            return;
        }
        ItemStack part = item.asQuantity(amount);
        this.trades.trade(
                trader, new ChestOrder(UUID.randomUUID(), trader.group(), window.page(), Kind.TAKE, slot, part));
    }
    // endregion
}
