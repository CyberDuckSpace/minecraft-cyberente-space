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
import de.datenente.cyberente.space.waiting.WaitingItems;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
import net.kyori.adventure.text.Component;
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
 *   <li>The items leave the inventory and are saved on the player as {@link Handover}, both in one file.
 *   <li>The database makes or changes the offer, at most once for each handover.
 *   <li>The handover is forgotten.
 * </ol>
 *
 * Whatever comes in between, the handover is still there and step 2 is done again: at the next join and every
 * {@link #TRY_AGAIN_TICKS} while the database is down.
 */
final class ConsignmentDesk implements Listener {

    private static final long TRY_AGAIN_TICKS = 30 * 20;

    /** More than a full shulker box with written books in it should not be loaded for a menu. */
    private static final int MAX_BYTES = 64 * 1024;

    /** The same for everything in one offer. */
    private static final int MAX_BYTES_TOGETHER = 2 * MAX_BYTES;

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
     * Stations that take the items back if nobody buys them: the one of this world, in the lobby all. In other worlds nothing can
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
        return waiting(player);
    }

    /** Whether the last one is not in the database yet, as message key: nothing can be sold or changed before. */
    Optional<String> waiting(Player player) {
        return Handover.of(player) == null ? Optional.empty() : Optional.of("auction.sell.waiting");
    }

    /**
     * Why nothing can be put into this offer here. Else it would bring items from one station to another: it all goes to the
     * one of the offer.
     */
    private Optional<String> problem(Player player, Offer offer) {
        boolean isHere = basesFor(player).stream().anyMatch(base -> base.id().equals(offer.base()));
        return isHere ? Optional.empty() : Optional.of("auction.change.other-station");
    }

    /** Why this item cannot be sold, or nothing at all. */
    Optional<String> problem(Player player, ItemStack item) {
        Optional<String> problem = problem(player);
        if (problem.isPresent()) return problem;
        if (item.isEmpty()) return Optional.of("auction.sell.empty-hand");
        if (GearSweep.without(item, run -> true) != item) return Optional.of("auction.sell.gear");
        if (item.getPersistentDataContainer().has(COIN)) return Optional.of("auction.sell.coins");
        if (Goods.bytes(List.of(item)).length > MAX_BYTES) return Optional.of("auction.sell.too-big");
        return Optional.empty();
    }

    /** @param offer what the item should go into; null for a new one */
    Optional<String> problem(Player player, @Nullable Offer offer, ItemStack item) {
        Optional<String> problem = problem(player, item);
        return problem.isPresent() || offer == null ? problem : problem(player, offer);
    }

    /** Why these cannot be in one offer. */
    Optional<String> problem(List<ItemStack> items) {
        return Goods.bytes(items).length > MAX_BYTES_TOGETHER
                ? Optional.of("auction.sell.too-big-together")
                : Optional.empty();
    }

    /**
     * Why an offer cannot be as in this draft. Everything is asked again, also whether all that was chosen is still there.
     */
    Optional<String> problem(Player player, SellDraft draft) {
        for (Choice choice : draft.choices()) {
            Optional<String> problem = problem(player, draft.offer(), choice.item());
            if (problem.isPresent()) return problem;
        }
        if (!Choice.areStillThere(player, draft.choices())) return Optional.of("auction.sell.one-missing");
        return waiting(player).or(() -> problem(draft.items()));
    }
    // endregion

    // region Handing in
    /**
     * Puts up what the player has chosen. If anything of it is not there any more, nothing happens. On the player's thread.
     *
     * @param draft what the player has agreed to, for a new offer
     */
    void sell(Player player, SellDraft draft, StationBase base) {
        take(
                player,
                draft,
                () -> Consignment.create(
                        player.getUniqueId(), player.getName(), draft.items(), draft.price(), base.id()));
    }

    /** Like {@link #sell} for an offer that is there: all changes at once or none. */
    void change(Player player, SellDraft draft, Offer offer) {
        List<ItemStack> added = draft.choices().stream().map(Choice::picked).toList();
        take(player, draft, () -> OfferChange.create(offer, draft.kept(), added, draft.price()));
    }

    private void take(Player player, SellDraft draft, Supplier<Handover> handover) {
        Optional<String> problem = problem(player, draft);
        if (problem.isPresent()) {
            this.messages.send(player, problem.get());
            return;
        }
        Handover made = handover.get();
        draft.choices().forEach(choice -> choice.take(player));
        made.save(player);
        // Must be on the disk before others can buy it
        WaitingItems.save(player);
        handIn(player, made);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        handInAgain(event.getPlayer());
    }

    private void handInAgain(Player player) {
        Handover handover = Handover.of(player);
        if (handover != null) handIn(player, handover);
    }

    private void handIn(Player player, Handover handover) {
        CompletableFuture<Boolean> work = switch (handover) {
            case Consignment consignment -> this.database.put(consignment);
            case OfferChange change -> this.database.change(change);
        };
        work.whenComplete(
                (isAccepted, error) -> this.scheduler.runOn(player, () -> settle(player, handover, isAccepted), null));
    }

    /** @param isAccepted null if the database failed: it may have the offer or not */
    private void settle(Player player, Handover handover, @Nullable Boolean isAccepted) {
        if (isAccepted == null) {
            this.messages.send(player, "auction.sell.waits");
            this.scheduler.runOnLater(player, () -> handInAgain(player), null, TRY_AGAIN_TICKS);
            return;
        }
        handover.clear(player);
        String key = switch (handover) {
            case Consignment _ -> isAccepted ? "auction.sell.done" : "auction.sell.too-many-stored";
            case OfferChange change when isAccepted -> "auction.change.done";
            case OfferChange change ->
                change.added().isEmpty() ? "auction.change.refused" : "auction.change.refused-stored";
        };
        this.messages.send(player, key, name(handover.base()));
    }
    // endregion

    /** Of a station. */
    Component name(String base) {
        return this.bases.find(base).name();
    }
}
