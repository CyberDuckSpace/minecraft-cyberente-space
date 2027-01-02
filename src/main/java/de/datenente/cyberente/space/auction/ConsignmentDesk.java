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
package de.datenente.cyberente.space.auction;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.lobby.LobbyGenerator;
import de.datenente.cyberente.space.missions.gear.GearSweep;
import de.datenente.cyberente.space.storage.StationBase;
import de.datenente.cyberente.space.storage.StationBases;
import de.datenente.cyberente.space.storage.StoredItems;
import de.datenente.cyberente.space.waiting.WaitingItems;
import java.util.List;
import java.util.Optional;
import org.bukkit.GameMode;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Takes items for the auction house:
 *
 * <ol>
 *   <li>The item leaves the inventory and is saved on the player as {@link Consignment}, both in one file.
 *   <li>The database gets the offer, at most once for each consignment.
 *   <li>The consignment is forgotten.
 * </ol>
 *
 * Whatever comes in between, the consignment is still there and step 2 is done again: at the next join and every
 * {@link #TRY_AGAIN_TICKS} while the database is down.
 */
final class ConsignmentDesk implements Listener {

    private static final long TRY_AGAIN_TICKS = 30 * 20;

    /** More than a full shulker box with written books in it should not be loaded for a menu. */
    private static final int MAX_BYTES = 64 * 1024;

    /** Space Coins as items of the core. */
    private static final NamespacedKey COIN = SpaceKeys.of("space_coin");

    private final TaskScheduler scheduler;
    private final Messages messages;
    private final AuctionDatabase database;
    private final StationBases bases;

    ConsignmentDesk(TaskScheduler scheduler, Messages messages, AuctionDatabase database, StationBases bases) {
        this.scheduler = scheduler;
        this.messages = messages;
        this.database = database;
        this.bases = bases;
    }

    // region What can be sold
    /**
     * Stations that take the item back if nobody buys it: the one of this world, in the lobby all. In other worlds nothing can
     * be sold, their inventories may have nothing to do with the stations. On the player's thread.
     */
    List<StationBase> basesFor(Player player) {
        if (LobbyGenerator.isLobby(player.getWorld())) return this.bases.all();
        return this.bases.of(player.getWorld()).stream().toList();
    }

    /** Why the player can sell nothing at the moment, as message key. On the player's thread. */
    Optional<String> problem(Player player) {
        if (basesFor(player).isEmpty()) return Optional.of("auction.sell.not-here");
        if (player.isDead()
                || player.getGameMode() == GameMode.CREATIVE
                || player.getGameMode() == GameMode.SPECTATOR) {
            return Optional.of("auction.sell.not-now");
        }
        if (Consignment.of(player) != null) return Optional.of("auction.sell.waiting");
        return Optional.empty();
    }

    /** Why this item cannot be sold, or nothing at all. */
    Optional<String> problem(Player player, ItemStack item) {
        Optional<String> problem = problem(player);
        if (problem.isPresent()) return problem;
        if (item.isEmpty()) return Optional.of("auction.sell.empty-hand");
        if (GearSweep.without(item, run -> true) != item) return Optional.of("auction.sell.gear");
        if (item.getPersistentDataContainer().has(COIN)) return Optional.of("auction.sell.coins");
        if (StoredItems.write(new ItemStack[] {item}).length > MAX_BYTES) return Optional.of("auction.sell.too-big");
        return Optional.empty();
    }
    // endregion

    // region Handing in
    /**
     * Puts up what the player has chosen. On the player's thread.
     *
     * @param choice what the player has agreed to sell; if the slot has something else by now, nothing happens
     */
    void sell(Player player, Choice choice, long price, StationBase base) {
        Optional<String> problem =
                choice.isStillThere(player) ? problem(player, choice.item()) : Optional.of("auction.sell.item-changed");
        if (problem.isPresent()) {
            this.messages.send(player, problem.get());
            return;
        }
        Consignment consignment =
                Consignment.create(player.getUniqueId(), player.getName(), choice.item(), price, base.id());
        player.getInventory().setItem(choice.slot(), null);
        consignment.save(player);
        // Must be on the disk before others can buy it
        WaitingItems.save(player);
        handIn(player, consignment);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        handInAgain(event.getPlayer());
    }

    private void handInAgain(Player player) {
        Consignment consignment = Consignment.of(player);
        if (consignment != null) handIn(player, consignment);
    }

    private void handIn(Player player, Consignment consignment) {
        this.database
                .put(consignment)
                .whenComplete((isAccepted, error) ->
                        this.scheduler.runOn(player, () -> settle(player, consignment, isAccepted), null));
    }

    /** @param isAccepted null if the database failed: it may have the offer or not */
    private void settle(Player player, Consignment consignment, @Nullable Boolean isAccepted) {
        if (isAccepted == null) {
            this.messages.send(player, "auction.sell.kept");
            this.scheduler.runOnLater(player, () -> handInAgain(player), null, TRY_AGAIN_TICKS);
            return;
        }
        consignment.clear(player);
        if (isAccepted) this.messages.send(player, "auction.sell.done");
        else
            this.messages.send(
                    player,
                    "auction.sell.refused",
                    this.bases.find(consignment.base()).name());
    }
    // endregion
}
