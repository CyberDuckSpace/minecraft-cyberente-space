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

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.money.MoneyService;
import de.datenente.cyberente.space.missions.gear.ToolShop;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

/** Says where to buy the tools for missions. Only what really can be bought: for the rest the leaders still lend it. */
final class ShopGuide implements ToolShop {

    private final Messages messages;
    private final Supplier<Optional<MoneyService>> money;
    private final List<ShopGroup> groups;
    private final ShopItems items;
    private final BooleanSupplier enabled;
    private final BooleanSupplier ownGoods;
    private final Supplier<Stream<ShopStation>> stations;

    /**
     * @param enabled whether players buy their tools themselves
     * @param ownGoods whether every station sells something else
     * @param stations those with a shopkeeper on this server
     */
    ShopGuide(
            Messages messages,
            Supplier<Optional<MoneyService>> money,
            List<ShopGroup> groups,
            ShopItems items,
            BooleanSupplier enabled,
            BooleanSupplier ownGoods,
            Supplier<Stream<ShopStation>> stations) {
        this.messages = messages;
        this.money = money;
        this.groups = groups;
        this.items = items;
        this.enabled = enabled;
        this.ownGoods = ownGoods;
        this.stations = stations;
    }

    /** An offer and where. */
    private record Found(ShopOffer offer, Set<ShopStation> stations) {}

    @Override
    public Optional<Component> whereToBuy(Player player, String item) {
        if (!this.enabled.getAsBoolean() || !player.hasPermission(ShopCommand.PERMISSION)) return Optional.empty();
        Optional<MoneyService> service = this.money.get();
        if (service.isEmpty() || this.items.create(item).isEmpty()) return Optional.empty();
        Stream<Found> offers = this.groups.stream()
                .flatMap(group -> group.offers().stream()
                        .filter(offer -> offer.isFor(item) && !this.items.isReplaced(offer))
                        .map(offer -> new Found(offer, group.stations())));
        Comparator<Found> cheapest =
                Comparator.comparingInt(found -> found.offer().price());
        if (!this.ownGoods.getAsBoolean()) {
            return offers.min(cheapest)
                    .map(found -> this.messages.text(
                            "shop.where.anywhere",
                            service.get().format(found.offer().price())));
        }
        Set<ShopStation> open = this.stations.get().collect(Collectors.toSet());
        ShopStation here = ShopStation.of(player.getWorld());
        return offers.map(found -> new Found(
                        found.offer(),
                        found.stations().stream()
                                // Nobody could say where that is
                                .filter(station -> station != ShopStation.OTHER && open.contains(station))
                                .collect(Collectors.toSet())))
                .filter(found -> !found.stations().isEmpty())
                .min(cheapest)
                .map(found -> this.messages.text(
                        "shop.where.station",
                        this.messages.text(nearest(found.stations(), here).nameKey()),
                        service.get().format(found.offer().price())));
    }

    private static ShopStation nearest(Set<ShopStation> stations, ShopStation here) {
        return stations.contains(here)
                ? here
                : stations.stream().min(Comparator.naturalOrder()).orElseThrow();
    }
}
