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

import de.datenente.cyberente.menu.Menu;
import de.datenente.cyberente.menu.MenuEntry;
import de.datenente.cyberente.menu.Menus;
import de.datenente.cyberente.messages.Messages;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Predicate;
import org.bukkit.entity.Player;

/** Everything the buyers want and what they pay, only to look at. She opens it from her window. */
final class PurchaseList {

    private final Messages messages;
    private final Menus menus;
    private final BuyList buyList;
    private final ShopItems items;
    private final ShopStations stations;
    private final BooleanSupplier ownGoods;
    private final Predicate<Player> hasPack;

    /**
     * @param ownGoods whether every station buys something else
     * @param hasPack whether a player sees our own pictures
     */
    PurchaseList(
            Messages messages,
            Menus menus,
            BuyList buyList,
            ShopItems items,
            ShopStations stations,
            BooleanSupplier ownGoods,
            Predicate<Player> hasPack) {
        this.messages = messages;
        this.menus = menus;
        this.buyList = buyList;
        this.items = items;
        this.stations = stations;
        this.ownGoods = ownGoods;
        this.hasPack = hasPack;
    }

    /** @param back to where the player sells */
    void show(Player player, Consumer<Player> back) {
        Menu.Builder menu = Menu.list(this.messages.text("sell.list.title"))
                .text(this.messages.text("sell.list.hint"))
                .back(back);
        for (ShopGroup group : this.buyList.groups()) {
            for (Goods goods : this.items.goods(group)) {
                MenuEntry entry = MenuEntry.of(
                        SaleWindow.price(this.messages, goods),
                        ShopItems.icon(goods.item(), this.hasPack.test(player)),
                        clicker -> show(clicker, back));
                boolean isElsewhere = this.ownGoods.getAsBoolean();
                menu.button(isElsewhere ? entry.withHint(this.stations.names(group.stations())) : entry);
            }
        }
        this.menus.show(player, menu.build());
    }
}
