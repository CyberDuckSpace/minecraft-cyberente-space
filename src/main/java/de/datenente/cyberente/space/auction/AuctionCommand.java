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

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import de.datenente.cyberente.commands.brigadier.Nodes;
import de.datenente.cyberente.commands.brigadier.TreeCommand;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.menus.Windows;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.OptionalLong;
import java.util.function.Consumer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/** {@code /auction [sell <price>|search <text>|own|orders]}. */
final class AuctionCommand extends Command implements TreeCommand {

    private static final String SELL = "sell";
    private static final String SEARCH = "search";
    private static final String OWN = "own";
    private static final String ORDERS = "orders";
    private static final int MAX_PRICE = 1_000_000_000;

    private final AuctionMenu menu;
    private final SellCounter counter;
    private final SellerMenu seller;
    private final Consumer<Player> orders;
    private final Messages messages;

    /** @param orders opens the pickup orders, or says that they are switched off */
    AuctionCommand(
            AuctionMenu menu, SellCounter counter, SellerMenu seller, Consumer<Player> orders, Messages messages) {
        super("auction", messages.raw("command.auction.description"), messages.raw("command.auction.usage"), List.of());
        this.setPermission(AuctionAccess.PERMISSION);
        this.menu = menu;
        this.counter = counter;
        this.seller = seller;
        this.orders = orders;
        this.messages = messages;
    }

    @Override
    public boolean execute(
            @NotNull CommandSender sender, @NotNull String commandLabel, @NotNull String @NotNull [] args) {
        if (!this.testPermission(sender)) return true;
        if (!(sender instanceof Player player)) {
            this.messages.send(sender, "common.player-only");
            return true;
        }
        if (args.length == 0) {
            this.menu.open(player);
            return true;
        }
        String rest = String.join(" ", Arrays.copyOfRange(args, 1, args.length));
        switch (args[0].toLowerCase(Locale.ROOT)) {
            case SELL -> sell(player, rest);
            case SEARCH -> this.menu.browse(player, rest.isBlank() ? OfferQuery.ALL : OfferQuery.search(rest));
            case OWN -> this.seller.own(player, this.menu::open);
            case ORDERS -> this.orders.accept(player);
            default -> this.messages.send(player, "common.usage", this.getUsage());
        }
        return true;
    }

    private void sell(Player player, String price) {
        if (price.isBlank()) {
            this.counter.open(player, this.menu::open);
            return;
        }
        OptionalLong amount = Windows.amount(price);
        if (amount.isEmpty()) this.messages.send(player, "auction.bad-price", price);
        else this.counter.offerHand(player, amount.getAsLong(), this.menu::open);
    }

    @Override
    public void arguments(LiteralArgumentBuilder<CommandSourceStack> root, Nodes nodes) {
        root.then(nodes.literal(SELL).then(nodes.number("price", 1, MAX_PRICE)))
                .then(nodes.literal(SEARCH).then(nodes.rest("text")))
                .then(nodes.literal(OWN))
                .then(nodes.literal(ORDERS));
    }
}
