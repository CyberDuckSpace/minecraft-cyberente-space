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
package de.datenente.cyberente.space.freight;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.freight.Order.Trip;
import de.datenente.cyberente.space.freight.TripDatabase.Acceptance;
import de.datenente.cyberente.space.payments.Cashier;
import de.datenente.cyberente.space.storage.StationBases;
import de.datenente.cyberente.space.vehicles.ship.cargo.Freighters;
import de.datenente.cyberente.space.vehicles.ship.cargo.Freighters.Freighter;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import java.util.logging.Logger;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.jspecify.annotations.Nullable;

/**
 * The orders that players here are carrying: loading at the crate, and delivering by itself as soon as the freighter has
 * landed in the station. What is kept here only saves questions; the database decides.
 */
final class FreightTrips implements Listener {

    /** So close to the crate the hold of the freighter has to be (blocks). */
    private static final double LOADING_DISTANCE = 12;

    /** So close to its freighter the carrier has to be in the station (blocks). */
    private static final double UNLOADING_DISTANCE = 24;

    private static final int CHECK_TICKS = 20;

    private final Logger logger;
    private final TaskScheduler scheduler;
    private final Messages messages;
    private final TripDatabase database;
    private final Cashier cashier;
    private final StationBases bases;
    private final Freighters freighters;
    private final BoxWorld boxes;
    private final BooleanSupplier enabled;

    private final Map<UUID, Order> orders = new ConcurrentHashMap<>();

    /** Carriers whose goods are being unloaded. */
    private final Set<UUID> delivering = ConcurrentHashMap.newKeySet();

    FreightTrips(
            Logger logger,
            TaskScheduler scheduler,
            Messages messages,
            TripDatabase database,
            Cashier cashier,
            StationBases bases,
            Freighters freighters,
            BoxWorld boxes,
            BooleanSupplier enabled) {
        this.logger = logger;
        this.scheduler = scheduler;
        this.messages = messages;
        this.database = database;
        this.cashier = cashier;
        this.bases = bases;
        this.freighters = freighters;
        this.boxes = boxes;
        this.enabled = enabled;
    }

    void start() {
        this.scheduler.runGlobalTimer(task -> checkAll(), CHECK_TICKS, CHECK_TICKS);
    }

    // region Known orders
    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        refresh(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        forget(event.getPlayer().getUniqueId());
    }

    /** Asks the database what the player is carrying. */
    CompletableFuture<Optional<Order>> refresh(UUID carrier) {
        return this.database.of(carrier).thenApply(order -> {
            if (order.isPresent()) this.orders.put(carrier, order.get());
            else forget(carrier);
            return order;
        });
    }

    void forget(UUID carrier) {
        this.orders.remove(carrier);
    }
    // endregion

    // region Steps of the carrier
    CompletableFuture<Acceptance> accept(Order order, Player player) {
        UUID carrier = player.getUniqueId();
        return this.database
                .accept(order.id(), carrier, player.getName())
                .thenCompose(result -> refresh(carrier).thenApply(ignored -> {
                    this.boxes.changed(order.crate().id());
                    return result;
                }));
    }

    CompletableFuture<Boolean> giveUp(Order order, UUID carrier) {
        return this.database.giveUp(order.id(), carrier).thenApply(isDone -> {
            forget(carrier);
            this.boxes.changed(order.crate().id());
            // The wage of a cargo box that was on the way
            this.cashier.payOut();
            return isDone;
        });
    }

    /** Into the freighter next to the crate. On the player's thread, at the crate. */
    void load(Player player, Order order, Location crate) {
        Optional<Freighter> ship = this.freighters.near(crate, LOADING_DISTANCE, List.of(player));
        if (ship.isEmpty()) {
            this.messages.send(player, "freight.no-ship", (int) LOADING_DISTANCE);
            return;
        }
        UUID carrier = player.getUniqueId();
        this.database
                .load(order.id(), carrier, ship.get().cargo())
                .thenCompose(isLoaded -> refresh(carrier).thenApply(ignored -> isLoaded))
                .whenComplete((isLoaded, error) -> {
                    if (error != null) this.messages.send(player, "common.database-unavailable");
                    else if (isLoaded) {
                        this.messages.send(
                                player,
                                "freight.loaded",
                                this.bases.find(order.base()).name());
                    } else this.messages.send(player, "freight.gone");
                });
    }
    // endregion

    // region Delivering
    private void checkAll() {
        if (!this.enabled.getAsBoolean()) return;
        this.orders.forEach((carrier, order) -> {
            Trip trip = order.trip();
            Player player = trip == null ? null : Bukkit.getPlayer(carrier);
            if (player != null) this.scheduler.runOn(player, () -> check(player, order, trip.ship()), null);
        });
    }

    /** @param ship null if the goods are in none */
    private void check(Player player, Order order, @Nullable UUID ship) {
        Location here = player.getLocation();
        Block block = here.getBlock();
        boolean isInStation = this.bases.isInStation(block)
                && this.bases
                        .at(block)
                        .filter(base -> base.id().equals(order.base()))
                        .isPresent();
        if (!isInStation || player.isDead()) return;
        boolean isHere = ship == null
                ? this.boxes.stands(order.crate().id(), here, UNLOADING_DISTANCE)
                : this.boxes.isShipNear(ship, here, UNLOADING_DISTANCE);
        if (isHere) deliver(player, order, ship);
    }

    private void deliver(Player player, Order order, @Nullable UUID ship) {
        UUID carrier = player.getUniqueId();
        if (!this.delivering.add(carrier)) return;
        this.database.deliver(order.id(), carrier, ship).whenComplete((isDone, error) -> {
            this.delivering.remove(carrier);
            // Without a database the next look tries again
            if (error != null) return;
            if (isDone) delivered(player, order);
            else refresh(carrier);
        });
    }

    private void delivered(Player player, Order order) {
        forget(player.getUniqueId());
        this.boxes.changed(order.crate().id());
        this.cashier.payOut();
        this.logger.info(player.getName() + " delivered " + order.stacks() + " stacks of "
                + order.crate().ownerName() + " for " + order.wage());
        this.cashier
                .money()
                .ifPresent(service -> this.messages.send(
                        player,
                        "freight.delivered",
                        service.text(order.wage()),
                        order.crate().ownerName()));
        this.scheduler.runGlobal(() -> {
            Player owner = Bukkit.getPlayer(order.crate().owner());
            if (owner == null) return;
            this.messages.send(
                    owner,
                    "freight.arrived",
                    player.getName(),
                    this.bases.find(order.base()).name());
        });
    }
    // endregion
}
