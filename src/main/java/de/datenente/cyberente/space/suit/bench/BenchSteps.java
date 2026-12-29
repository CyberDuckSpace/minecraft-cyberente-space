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
import de.datenente.cyberente.space.shop.ShopTill;
import de.datenente.cyberente.space.suit.SuitItems;
import de.datenente.cyberente.space.suit.bench.SuitWorkshop.Part;
import de.datenente.cyberente.space.suit.bench.SuitWorkshop.Result;
import de.datenente.cyberente.space.suit.modules.ModuleItems;
import de.datenente.cyberente.space.suit.modules.ModuleItems.Kind;
import de.datenente.cyberente.space.suit.modules.SuitModule;
import de.datenente.cyberente.space.upgrades.Upgrade;
import de.datenente.cyberente.space.upgrades.UpgradeKits;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * What a click at the bench does, the same for the window and the list, with the answer for the player. What is bought is
 * built in in the same tick. If that is no longer possible it stays in the inventory as an item and can be built in later.
 */
final class BenchSteps {

    /** Hears how a step ended. */
    @FunctionalInterface
    interface Done {
        /** @param isTold whether the player has the text in the chat already */
        void accept(Component text, boolean isTold);
    }

    private final Messages messages;
    private final SuitWorkshop workshop;
    private final BenchCounter counter;
    private final ModuleItems modules;
    private final UpgradeKits kits;
    private final Consumer<Player> onBuilt;

    /** @param onBuilt hears when something was built in, for the noise */
    BenchSteps(
            Messages messages,
            SuitWorkshop workshop,
            BenchCounter counter,
            ModuleItems modules,
            UpgradeKits kits,
            Consumer<Player> onBuilt) {
        this.messages = messages;
        this.workshop = workshop;
        this.counter = counter;
        this.modules = modules;
        this.kits = kits;
        this.onBuilt = onBuilt;
    }

    // region Modules
    /** One that is not built in yet; for its next level there is {@link #improve}. */
    void buy(Player player, Part part, Kind kind, Done done) {
        Result check = this.workshop
                .item(player, part)
                .map(suit -> this.workshop.check(suit, kind))
                .orElse(Result.GONE);
        // Not paid for in vain
        if (check != Result.DONE) {
            done.accept(text(check, this.modules.name(kind)), false);
            return;
        }
        Supplier<Component> build = () -> install(player, part, kind);
        this.counter.buy(
                player,
                this.modules.create(kind),
                this.counter.price(kind),
                ShopTill.Destination.INVENTORY,
                answer(player, build, done));
    }

    /** @param build what comes after the delivery */
    private static ShopTill.Answer answer(Player player, Supplier<Component> build, Done done) {
        return (buyer, text, isDelivered) -> {
            // Also in the chat, where it stays
            buyer.sendMessage(text);
            // Not for somebody who has left and come back
            if (buyer != player) return;
            if (isDelivered) done.accept(build.get(), false);
            else done.accept(text, true);
        };
    }

    Component install(Player player, Part part, Kind kind) {
        return built(player, this.workshop.install(player, part, kind), this.modules.name(kind));
    }

    /** @param from the place of the module */
    Component install(Player player, Part part, Kind kind, int from) {
        return built(player, this.workshop.install(player, part, kind, from), this.modules.name(kind));
    }

    private Component built(Player player, Result result, Component name) {
        if (result != Result.DONE) return text(result, name);
        this.onBuilt.accept(player);
        return this.messages.text("suit.bench.installed", name);
    }

    Component remove(Player player, Part part, SuitModule module) {
        int level = this.workshop
                .item(player, part)
                .map(suit -> SuitItems.modulesOf(suit).level(module))
                .orElse(0);
        Component name = this.modules.name(new Kind(module, Math.max(1, level)));
        Result result = this.workshop.remove(player, part, module);
        return result == Result.DONE ? this.messages.text("suit.bench.removed", name) : text(result, name);
    }
    // endregion

    // region Upgrades
    /**
     * The next level. One that is paid and lies in the inventory is built in first; else it gets from the counter right into
     * the item, and into the inventory only if that is gone by then.
     */
    void improve(Player player, Part part, Upgrade upgrade, int level, Done done) {
        Component name = name(upgrade, level);
        Result check = this.workshop
                .item(player, part)
                .map(item -> this.workshop.check(item, upgrade, level))
                .orElse(Result.GONE);
        if (check != Result.DONE) {
            done.accept(text(check, name), false);
            return;
        }
        Supplier<Component> build = () -> built(player, this.workshop.improve(player, part, upgrade, level), name);
        if (this.workshop.hasKit(player, upgrade, level)) {
            done.accept(build.get(), false);
            return;
        }
        AtomicBoolean isBuilt = new AtomicBoolean();
        ShopTill.Destination intoItem = buyer -> {
            // Not for somebody who has left and come back
            isBuilt.set(buyer == player && this.workshop.build(player, part, upgrade, level) == Result.DONE);
            return isBuilt.get();
        };
        Supplier<Component> tell = () -> isBuilt.get() ? built(player, Result.DONE, name) : build.get();
        ItemStack kit = this.kits.create(upgrade, level);
        this.counter.buy(player, kit, upgrade.price(level), intoItem, answer(player, tell, done));
    }

    Component name(Upgrade upgrade, int level) {
        return ModuleUpgrades.module(upgrade.id())
                .map(module -> this.modules.name(new Kind(module, level)))
                .orElseGet(() ->
                        this.messages.text("suit.module.with-level", this.messages.text(upgrade.nameKey()), level));
    }
    // endregion

    /** Why it did not work. */
    Component text(Result result, Component name) {
        return switch (result) {
            case DONE, ALREADY_THERE -> this.messages.text("suit.bench.already-there", name);
            case GONE -> this.messages.text("suit.bench.gone");
            case NO_SLOT -> this.messages.text("suit.bench.no-slot");
            case BACKPACK_FULL -> this.messages.text("suit.bench.backpack-full");
            case INVENTORY_FULL -> this.messages.text("suit.bench.full");
        };
    }
}
