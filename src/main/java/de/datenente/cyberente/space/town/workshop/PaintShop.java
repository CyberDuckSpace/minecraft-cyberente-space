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
package de.datenente.cyberente.space.town.workshop;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.money.MoneyService;
import de.datenente.cyberente.space.missions.gear.Gear;
import de.datenente.cyberente.space.shop.ShopTill;
import de.datenente.cyberente.space.vehicles.VehiclePaint;
import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Supplier;
import java.util.stream.IntStream;
import net.kyori.adventure.text.Component;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * Paints packed vehicles for a few coins. The vehicle itself is handed in at the till and the painted one is what gets bought:
 * so there is always exactly one, whatever fails in between. On the player's thread.
 */
final class PaintShop {

    /** For one vehicle, in coins. */
    static final long PRICE = 10;

    static final ShopTill.Counter COUNTER = new ShopTill.Counter(
            "town_paint",
            new ShopTill.Texts(
                    "town.workshop.closed",
                    "town.workshop.paint.order-open",
                    "town.workshop.full",
                    "town.workshop.paint.order-kept",
                    "town.workshop.paint.not-enough",
                    "town.workshop.paint.order-full",
                    "town.workshop.paint.done"));

    private final Messages messages;
    private final VehiclePaint paint;
    private final Supplier<Optional<MoneyService>> money;
    private final ShopTill till;

    /** @param money empty while the money is switched off */
    PaintShop(Messages messages, VehiclePaint paint, Supplier<Optional<MoneyService>> money, ShopTill till) {
        this.messages = messages;
        this.paint = paint;
        this.money = money;
        this.till = till;
    }

    /**
     * A vehicle in the inventory. The menu can be old: another item there is not meant.
     *
     * @param item as it was
     */
    record Vehicle(int slot, ItemStack item) {}

    boolean isOpen() {
        return this.money.get().isPresent();
    }

    /** What is lent for a mission stays as it is. */
    List<Vehicle> vehicles(Player player) {
        return IntStream.range(0, player.getInventory().getStorageContents().length)
                .mapToObj(slot -> vehicle(player, slot))
                .flatMap(Optional::stream)
                .toList();
    }

    private Optional<Vehicle> vehicle(Player player, int slot) {
        ItemStack item = player.getInventory().getItem(slot);
        return this.paint.takes(item) && !Gear.isGear(item)
                ? Optional.of(new Vehicle(slot, item.clone()))
                : Optional.empty();
    }

    boolean isThere(Player player, Vehicle vehicle) {
        return vehicle(player, vehicle.slot()).filter(vehicle::equals).isPresent();
    }

    /** As text. */
    Component priceOf(Vehicle vehicle) {
        long price = price(vehicle.item());
        return this.money.get().map(service -> service.text(price)).orElse(Component.empty());
    }

    VehiclePaint colors() {
        return this.paint;
    }

    private static long price(ItemStack item) {
        return PRICE * item.getAmount();
    }

    /** Orders from before a crash are handed out now. */
    void deliver(Player player) {
        this.till.deliver(player);
    }

    /** @param answer gets what happened, and whether it is painted */
    void paint(Player player, Vehicle vehicle, String color, BiConsumer<Component, Boolean> answer) {
        if (!isThere(player, vehicle)) {
            answer.accept(this.messages.text("town.workshop.paint.gone"), false);
            return;
        }
        ItemStack painted = this.paint.painted(vehicle.item(), color);
        if (player.getGameMode() == GameMode.CREATIVE) {
            player.getInventory().setItem(vehicle.slot(), painted);
            answer.accept(this.messages.text("town.workshop.paint.free", painted.effectiveName()), true);
            return;
        }
        this.till.buy(
                player,
                painted,
                painted.getAmount(),
                price(painted),
                () -> handIn(player, vehicle),
                buyer -> putBack(buyer, vehicle.slot(), painted),
                (buyer, text, isPainted) -> {
                    // Also in the chat, where it stays
                    buyer.sendMessage(text);
                    // Not for somebody who has left and come back
                    if (buyer == player) answer.accept(text, isPainted);
                });
    }

    private static Optional<List<ItemStack>> handIn(Player player, Vehicle vehicle) {
        player.getInventory().setItem(vehicle.slot(), null);
        return Optional.of(List.of(vehicle.item()));
    }

    /** Where it was, unless something else is there by now. */
    private static boolean putBack(Player player, int slot, ItemStack painted) {
        ItemStack there = player.getInventory().getItem(slot);
        if (there != null && !there.isEmpty()) return false;
        player.getInventory().setItem(slot, painted);
        return true;
    }
}
