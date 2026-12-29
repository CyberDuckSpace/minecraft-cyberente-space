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
import de.datenente.cyberente.scheduler.TaskHandle;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.storage.StorageDatabase.Access;
import de.datenente.cyberente.space.storage.StorageDatabase.Opened;
import de.datenente.cyberente.space.storage.StorageState.Opening;
import de.datenente.cyberente.space.storage.StorageState.Settling;
import de.datenente.cyberente.utils.hibernate.HibernateDatabase;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryCloseEvent.Reason;
import org.jspecify.annotations.Nullable;

/**
 * Opens compartments and brings every change into the database without losing or doubling an item:
 *
 * <ol>
 *   <li>The compartment is locked for this server and loaded.
 *   <li>Each tick a change is saved on the player ({@link StorageChange}), next to the inventory it belongs to.
 *   <li>At least every second and on closing the file of the player is written, only then the database.
 *   <li>With the last change the compartment is unlocked.
 * </ol>
 *
 * If the server crashes, both are as in the file of the player: what the database does not have yet is saved again at the
 * next start ({@link StorageRecovery}). If the database is gone, the change waits on the player and the compartment stays
 * locked until it is saved. A player has one compartment open at a time.
 */
final class StorageDesk {

    private static final int WRITE_TICKS = 20;

    /** A database that is gone answers only after half a minute; players are told earlier. */
    static final long PATIENCE_TICKS = 5 * 20;

    private static final long CLOSE_SECONDS = 8;

    private final Logger logger;
    private final TaskScheduler scheduler;
    private final Messages messages;
    private final StorageDatabase database;
    private final BooleanSupplier enabled;
    private final StorageQueue queue = new StorageQueue();
    private final Map<UUID, StorageState> states = new ConcurrentHashMap<>();

    StorageDesk(
            Logger logger,
            TaskScheduler scheduler,
            Messages messages,
            StorageDatabase database,
            BooleanSupplier enabled) {
        this.logger = logger;
        this.scheduler = scheduler;
        this.messages = messages;
        this.database = database;
        this.enabled = enabled;
    }

    /** Whether the player can still use this chest. On the player's thread. */
    boolean canReach(Player player, Location place) {
        return this.enabled.getAsBoolean() && ChestClicks.canReach(player, place);
    }

    private boolean canReach(Player player, StorageView view) {
        return this.enabled.getAsBoolean() && view.canReach(player);
    }

    // region Opening
    /** On the player's thread. */
    void open(Player player, StorageVisit visit) {
        UUID uuid = player.getUniqueId();
        if (!this.database.isAvailable()) {
            this.messages.send(player, "common.database-unavailable");
            return;
        }
        Opening opening = new Opening();
        StorageState before = this.states.putIfAbsent(uuid, opening);
        if (before instanceof Settling settling) {
            this.messages.send(player, "storage.settling");
            settle(uuid, settling);
        }
        // Clicked twice
        if (before != null) return;
        this.scheduler.runOnLater(player, () -> giveUp(player, opening), null, PATIENCE_TICKS);
        this.queue
                .submit(uuid, () -> this.database.open(visit.compartment(), uuid))
                .whenComplete((opened, error) -> answer(player, opening, opened, error, () -> {
                    show(player, opening, new StorageView(visit, opened, this.messages), opened.isMoreWaiting());
                }));
    }

    private void giveUp(Player player, Opening opening) {
        if (this.states.get(player.getUniqueId()) != opening) return;
        opening.giveUp();
        this.messages.send(player, "common.database-unavailable");
    }

    /** On a thread of the database. */
    private void answer(
            Player player, Opening opening, @Nullable Opened opened, @Nullable Throwable error, Runnable show) {
        UUID uuid = player.getUniqueId();
        if (opened == null) {
            boolean isUnreadable =
                    error != null && HibernateDatabase.unwrap(error) instanceof StoredItems.UnreadableException;
            if (!opening.isGivenUp()) {
                tell(uuid, isUnreadable ? "storage.unreadable" : "common.database-unavailable");
            }
            // It may be locked all the same, if only the answer got lost
            release(uuid, opening);
        } else if (opened.access() != Access.OPEN) {
            this.states.remove(uuid, opening);
            if (!opening.isGivenUp()) {
                tell(uuid, refusal(opened.access()));
            }
        } else {
            TaskHandle next = this.scheduler.runOn(player, show, () -> release(uuid, opening));
            // The player has left
            if (next == null) release(uuid, opening);
        }
    }

    private static String refusal(Access access) {
        return switch (access) {
            case IN_USE -> "storage.in-use";
            case MISSING -> "storage.page-missing";
            default -> "storage.locked";
        };
    }

    private void show(Player player, Opening opening, StorageView view, boolean isMoreWaiting) {
        UUID uuid = player.getUniqueId();
        if (opening.isGivenUp() || !player.isConnected() || !canReach(player, view)) {
            release(uuid, opening);
            return;
        }
        if (!this.states.replace(uuid, opening, view)) return;
        player.openInventory(view.getInventory());
        // Another plugin does not want it
        if (!view.isShownTo(player)) {
            leave(player, view, Reason.PLUGIN);
            return;
        }
        ChestSound.at(view.place()).open(player);
        if (isMoreWaiting) this.messages.send(player, "storage.more-waiting");
        int[] ticks = {0};
        this.scheduler.runOnTimer(
                player,
                task -> {
                    if (this.states.get(uuid) == view) watch(player, view, ++ticks[0]);
                    else task.cancel();
                },
                null,
                1,
                1);
    }

    /** It is not shown to the player after all. */
    private void release(UUID uuid, Opening opening) {
        Settling settling = new Settling(null);
        if (this.states.replace(uuid, opening, settling)) settle(uuid, settling);
    }
    // endregion

    // region While it is open
    private void watch(Player player, StorageView view, int ticks) {
        if (!view.isShownTo(player)) {
            leave(player, view, Reason.UNKNOWN);
        } else if (!canReach(player, view)) {
            player.closeInventory();
        } else {
            view.capture(player);
            if (ticks % WRITE_TICKS == 0) write(player, view);
        }
    }

    private void write(Player player, StorageView view) {
        StorageChange change = view.change();
        if (view.isWritten() || change == null) return;
        view.write(player);
        // Later ones wait: the newest one has everything
        if (!view.startSaving()) return;
        save(player, view, change);
    }

    private void save(Player player, StorageView view, StorageChange change) {
        this.queue
                .submit(player.getUniqueId(), () -> this.database.save(change))
                .whenComplete((ignored, error) ->
                        this.scheduler.runOn(player, () -> saved(player, view, change, error), null));
    }

    private void saved(Player player, StorageView view, StorageChange change, @Nullable Throwable error) {
        if (error == null && change.cursor() == null) change.clear(player);
        if (this.states.get(player.getUniqueId()) != view) return;
        StorageChange newest = view.written();
        if (error != null) {
            // Everything is safe on the player, but nothing more should come
            player.closeInventory();
        } else if (newest != null && newest != change) {
            save(player, view, newest);
        } else {
            view.endSaving();
        }
    }

    /** A click on something that is no place for items. */
    void click(Player player, StorageView view, int slot) {
        view.click(player, slot).ifPresent(button -> {
            // A click must not change what is open
            this.scheduler.runOn(player, () -> closeFor(player, button.onClick()), null);
        });
    }

    /** What the button does may need the compartment, so it waits until that is saved and unlocked. */
    private void closeFor(Player player, Consumer<Player> next) {
        player.closeInventory();
        long[] ticks = {0};
        this.scheduler.runOnTimer(
                player,
                task -> {
                    if (this.states.get(player.getUniqueId()) == null) {
                        task.cancel();
                        next.accept(player);
                    } else if (++ticks[0] > PATIENCE_TICKS) {
                        task.cancel();
                    }
                },
                null,
                1,
                1);
    }

    /** The inventory closes, for whatever reason. On the player's thread. */
    void closed(Player player, StorageView view, Reason reason) {
        if (this.states.get(player.getUniqueId()) == view) leave(player, view, reason);
    }

    private void leave(Player player, StorageView view, Reason reason) {
        UUID uuid = player.getUniqueId();
        // While changing the world, isDead() is true for the living as well
        boolean isDead = reason == Reason.DEATH || player.getHealth() <= 0;
        view.putAway(player, isDead);
        view.capture(player);
        Settling settling = new Settling(view.change());
        this.states.put(uuid, settling);
        if (!isDead || view.isWritten()) {
            if (!view.isWritten()) view.write(player);
            settle(uuid, settling);
            return;
        }
        // What the dead lose lies in the world a moment later: then it is no longer in their file as well
        Runnable later = () -> settle(uuid, settling);
        TaskHandle next = this.scheduler.runOnLater(
                player,
                () -> {
                    view.write(player);
                    later.run();
                },
                later,
                1);
        if (next == null) later.run();
    }
    // endregion

    // region Settling
    /** Goes on with what a crash or a lost database has left. On the player's thread, for players who are not there on any. */
    void recover(UUID uuid, @Nullable StorageChange change) {
        Settling settling = new Settling(change);
        if (this.states.putIfAbsent(uuid, settling) == null) settle(uuid, settling);
    }

    /** Tries again what has failed. */
    void retry() {
        if (!this.database.isAvailable()) return;
        this.states.forEach((uuid, state) -> {
            if (state instanceof Settling settling) settle(uuid, settling);
        });
    }

    private void settle(UUID uuid, Settling settling) {
        if (!settling.begin()) return;
        StorageChange change = settling.change();
        this.queue.submit(uuid, () -> this.database.settle(uuid, change)).whenComplete((ignored, error) -> {
            if (error != null) {
                settling.failed();
                if (settling.isNews()) tell(uuid, "storage.kept");
                return;
            }
            this.states.remove(uuid, settling);
            Player player = change == null ? null : Bukkit.getPlayer(uuid);
            if (player != null) this.scheduler.runOn(player, () -> change.clear(player), null);
        });
    }

    /** From any thread. */
    private void tell(UUID uuid, String key) {
        this.scheduler.runGlobal(() -> {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null) this.messages.send(player, key);
        });
    }
    // endregion

    // region End
    /** The server stops: no events and tasks come any more. Waits until everything is saved. */
    void shutdown() {
        this.states.forEach((uuid, state) -> {
            switch (state) {
                case StorageView view -> stop(uuid, view);
                case Opening opening -> release(uuid, opening);
                case Settling settling -> settle(uuid, settling);
            }
        });
        if (this.queue.await(CLOSE_SECONDS)) return;
        this.logger.warning("Not every storage could be saved in time; that is done at the next start");
    }

    private void stop(UUID uuid, StorageView view) {
        Player player = Bukkit.getPlayer(uuid);
        // Else it stays locked and the next start saves what is on the player
        if (player == null || !Bukkit.isOwnedByCurrentRegion(player)) return;
        try {
            leave(player, view, Reason.PLUGIN);
            player.closeInventory();
        } catch (RuntimeException ex) {
            // It is saved on the player since the last tick. Left at the mouse it would come back twice
            player.setItemOnCursor(null);
            this.logger.log(Level.WARNING, "The storage of " + uuid + " is saved at the next start", ex);
        }
    }
    // endregion
}
