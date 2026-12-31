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
package de.datenente.cyberente.space.suit.bench;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.battery.gear.Repairs;
import de.datenente.cyberente.space.battery.gear.Repairs.Paid;
import de.datenente.cyberente.space.battery.gear.Repairs.Way;
import de.datenente.cyberente.space.shop.ShopTill;
import de.datenente.cyberente.space.suit.bench.SuitWorkshop.Part;
import de.datenente.cyberente.space.upgrades.Price;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import java.util.stream.Stream;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * Repairs devices at the bench, for coins or for material. A repair gets from the counter right into the device, and into the
 * inventory only if that is gone by then; from there the next repair of such a device takes it for free. On the player's
 * thread.
 */
final class BenchRepairs {

    private final Messages messages;
    private final SuitWorkshop workshop;
    private final BenchCounter counter;
    private final Repairs repairs;
    private final Consumer<Player> onRepaired;

    /** @param onRepaired hears of every repair, for the noise */
    BenchRepairs(
            Messages messages,
            SuitWorkshop workshop,
            BenchCounter counter,
            Repairs repairs,
            Consumer<Player> onRepaired) {
        this.messages = messages;
        this.workshop = workshop;
        this.counter = counter;
        this.repairs = repairs;
        this.onRepaired = onRepaired;
    }

    /**
     * What can be clicked.
     *
     * @param label what happens
     * @param price what it costs, or that it is paid already
     */
    record Offer(Way way, Component label, Component price, Material icon) {}

    // region Looking
    /** Nothing for what is no device or not worn. */
    List<Offer> offers(Player player, ItemStack item) {
        Paid repair = needed(item).orElse(null);
        if (repair == null) return List.of();
        if (findKit(player, repair) >= 0) {
            Component label = this.messages.text("battery.repair.use-kit");
            return List.of(new Offer(Way.COINS, label, this.messages.text("suit.window.kit"), Material.ANVIL));
        }
        return ways(repair).map(way -> offer(way, repair)).toList();
    }

    private Offer offer(Way way, Paid repair) {
        Component label = this.messages.text("battery.repair.label", repair.percent());
        Component price = this.counter.text(this.repairs.price(repair, way));
        Material icon = way == Way.COINS ? Material.ANVIL : Material.AMETHYST_SHARD;
        return new Offer(way, label, this.messages.text("suit.window.price", price), icon);
    }

    /** What this server can take for it. If that is nothing it is free, and one button is enough. */
    private Stream<Way> ways(Paid repair) {
        List<Way> ways = Stream.of(Way.values())
                .filter(way -> this.counter.asksFor(this.repairs.price(repair, way)))
                .toList();
        return ways.isEmpty() ? Stream.of(Way.COINS) : ways.stream();
    }

    /** What is left to do: everything it is worn. */
    private Optional<Paid> needed(ItemStack item) {
        int worn = this.repairs.worn(item);
        return worn == 0 ? Optional.empty() : this.repairs.device(item).map(kind -> new Paid(kind, worn));
    }

    private static int findKit(Player player, Paid repair) {
        return SuitWorkshop.find(
                player,
                item -> Repairs.paid(item)
                        .filter(paid -> paid.kind() == repair.kind())
                        .isPresent());
    }
    // endregion

    // region Repairing
    void repair(Player player, Part part, Way way, BenchSteps.Done done) {
        Paid repair = this.workshop.item(player, part).flatMap(this::needed).orElse(null);
        if (repair == null) {
            done.accept(this.messages.text("battery.repair.not-needed"), false);
            return;
        }
        int slot = findKit(player, repair);
        if (slot >= 0) {
            Paid paid = Repairs.paid(this.workshop.get(player, slot)).orElseThrow();
            boolean isDone = apply(player, part, paid);
            if (isDone) this.workshop.set(player, slot, null);
            done.accept(result(player, isDone), false);
            return;
        }
        // The planet of the material or the money may be gone since the menu was opened
        if (ways(repair).noneMatch(way::equals)) {
            done.accept(this.messages.text("suit.bench.gone"), false);
            return;
        }
        buy(player, part, repair, this.repairs.price(repair, way), done);
    }

    private void buy(Player player, Part part, Paid repair, Price price, BenchSteps.Done done) {
        AtomicBoolean isDone = new AtomicBoolean();
        ShopTill.Destination intoDevice = buyer -> {
            // Not for somebody who has left and come back
            isDone.set(buyer == player && apply(player, part, repair));
            return isDone.get();
        };
        this.counter.buy(
                player,
                this.repairs.kit(repair),
                price,
                intoDevice,
                BenchSteps.answer(player, () -> result(player, isDone.get()), done));
    }

    /** @return false if the device is gone; then nothing changes */
    private boolean apply(Player player, Part part, Paid repair) {
        ItemStack item = this.workshop.item(player, part).orElse(null);
        if (item == null
                || this.repairs.device(item).filter(repair.kind()::equals).isEmpty()) return false;
        this.workshop.set(player, part.place(), this.repairs.repaired(item, repair));
        return true;
    }

    private Component result(Player player, boolean isDone) {
        if (!isDone) return this.messages.text("suit.bench.gone");
        this.onRepaired.accept(player);
        return this.messages.text("battery.repair.done");
    }
    // endregion
}
