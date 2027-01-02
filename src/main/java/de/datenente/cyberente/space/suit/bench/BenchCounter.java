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
import de.datenente.cyberente.money.MoneyService;
import de.datenente.cyberente.space.features.CreativeFree;
import de.datenente.cyberente.space.missions.MissionItem;
import de.datenente.cyberente.space.ores.OreItem;
import de.datenente.cyberente.space.ores.PlanetOre;
import de.datenente.cyberente.space.shop.ShopTill;
import de.datenente.cyberente.space.suit.modules.ModuleItems.Kind;
import de.datenente.cyberente.space.upgrades.Price;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * Sells modules for Space Coins, moon crystals, Mars ore, glow resin and scutes. The money goes through the till of the shop, which also keeps
 * what was handed in until the money is paid. A server without money only takes the crystals and the ore; an ore whose
 * planet is switched off is not asked for. What is free in creative mode has a switch, its price is only shown.
 */
final class BenchCounter {

    static final ShopTill.Counter COUNTER = new ShopTill.Counter(
            "suit_bench",
            new ShopTill.Texts(
                    "suit.bench.disabled",
                    "suit.bench.order-open",
                    "suit.bench.full",
                    "suit.bench.order-kept",
                    "suit.bench.not-enough",
                    "suit.bench.order-full",
                    "suit.bench.bought"));

    private final Messages messages;
    private final SuitPrices prices;
    private final Map<PlanetOre, OreItem> ores;
    private final MissionItem scute;
    private final Supplier<Optional<MoneyService>> money;
    private final ShopTill till;
    private final CreativeFree free;

    /** @param scute of an armadillo */
    BenchCounter(
            Messages messages,
            SuitPrices prices,
            Map<PlanetOre, OreItem> ores,
            MissionItem scute,
            Supplier<Optional<MoneyService>> money,
            ShopTill till,
            CreativeFree free) {
        this.messages = messages;
        this.prices = prices;
        this.ores = ores;
        this.scute = scute;
        this.money = money;
        this.till = till;
        this.free = free;
    }

    // region Price
    Price price(Kind kind) {
        return this.prices.price(kind.module(), kind.level());
    }

    /** The price as text, with only what is asked for on this server. */
    Component text(Price price) {
        List<Component> parts = new ArrayList<>();
        this.money
                .get()
                .filter(service -> price.coins() > 0)
                .ifPresent(service ->
                        parts.add(this.messages.text("suit.bench.price-coins", service.text(price.coins()))));
        materials(price).forEach((ore, amount) -> parts.add(amount(ore, amount)));
        return parts.isEmpty()
                ? this.messages.text("suit.bench.free")
                : Component.join(JoinConfiguration.commas(true), parts);
    }

    private Component amount(MissionItem ore, int amount) {
        return this.messages.text("suit.bench.price-item", amount, ore.name());
    }

    /** Whether somebody has to give anything for it on this server. */
    boolean asksFor(Price price) {
        boolean takesCoins = price.coins() > 0 && this.money.get().isPresent();
        return takesCoins || !materials(price).isEmpty();
    }

    private Map<MissionItem, Integer> materials(Price price) {
        Map<MissionItem, Integer> materials = new LinkedHashMap<>();
        add(materials, this.ores.get(PlanetOre.MOON_CRYSTAL), price.crystals());
        add(materials, this.ores.get(PlanetOre.MARS_ORE), price.ore());
        add(materials, this.ores.get(PlanetOre.GLOW_RESIN), price.resin());
        add(materials, this.scute, price.scutes());
        return materials;
    }

    private static void add(Map<MissionItem, Integer> materials, MissionItem item, int amount) {
        if (amount > 0 && item.isAvailable()) materials.put(item, amount);
    }
    // endregion

    // region Buying
    /** Orders from before a crash are handed out now. */
    void deliver(Player player) {
        this.till.deliver(player);
    }

    /**
     * The item lies in the inventory or is in its destination when {@code answer} hears of a delivery.
     *
     * @param item a module or a kit
     */
    void buy(Player player, ItemStack item, Price price, ShopTill.Destination destination, ShopTill.Answer answer) {
        boolean isFree = this.free.coins(player) || this.free.items(player);
        if (!this.free.coins(player) && price.coins() > 0 && this.money.get().isPresent()) {
            this.till.buy(player, item, 1, price.coins(), () -> handIn(player, price, answer), destination, answer);
            return;
        }
        boolean needsRoom = destination == ShopTill.Destination.INVENTORY;
        if (needsRoom && player.getInventory().firstEmpty() < 0) {
            answer.accept(player, this.messages.text("suit.bench.full"), false);
        } else if (handIn(player, price, answer).isPresent()) {
            if (!destination.takes(player)) give(player, item);
            String key = isFree ? "creative.free" : "suit.bench.traded";
            answer.accept(player, this.messages.text(key, item.effectiveName()), true);
        }
    }

    private static void give(Player player, ItemStack item) {
        player.getInventory()
                .addItem(item)
                .values()
                .forEach(rest -> player.getWorld().dropItem(player.getLocation(), rest));
    }

    /** All or nothing: empty if something is missing. */
    private Optional<List<ItemStack>> handIn(Player player, Price price, ShopTill.Answer answer) {
        if (this.free.items(player)) return Optional.of(List.of());
        Map<MissionItem, Integer> materials = materials(price);
        List<Component> missing = new ArrayList<>();
        materials.forEach((ore, amount) -> {
            int left = amount - ore.count(player.getInventory());
            if (left > 0) missing.add(amount(ore, left));
        });
        if (!missing.isEmpty()) {
            Component list = Component.join(JoinConfiguration.commas(true), missing);
            answer.accept(player, this.messages.text("suit.bench.missing", list), false);
            return Optional.empty();
        }
        List<ItemStack> handedIn = new ArrayList<>();
        materials.forEach((ore, amount) -> {
            ore.take(player.getInventory(), amount);
            handedIn.addAll(ore.stacks(amount));
        });
        return Optional.of(handedIn);
    }
    // endregion
}
