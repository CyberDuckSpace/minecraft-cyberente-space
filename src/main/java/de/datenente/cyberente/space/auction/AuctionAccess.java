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
import de.datenente.cyberente.money.MoneyService;
import de.datenente.cyberente.space.menus.Windows;
import de.datenente.cyberente.space.modes.SpaceMode;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

/**
 * Who may do something at the moment. Every click asks this again. Used for the auction house and, with another switch, for
 * the pickup orders.
 */
public final class AuctionAccess {

    public static final String PERMISSION = "cyberente.auction";

    /** Removes offers, orders and crates of others. */
    public static final String ADMIN = "cyberente.auction.admin";

    private final Messages messages;
    private final Windows windows;
    private final Supplier<Optional<MoneyService>> money;
    private final SpaceMode mode;
    private final BooleanSupplier enabled;

    /** @param money empty while the money is switched off */
    public AuctionAccess(
            Messages messages,
            Windows windows,
            Supplier<Optional<MoneyService>> money,
            SpaceMode mode,
            BooleanSupplier enabled) {
        this.messages = messages;
        this.windows = windows;
        this.money = money;
        this.mode = mode;
        this.enabled = enabled;
    }

    /** What a player has at this moment. */
    public record Visit(MoneyService service, long balance) {

        public Component money() {
            return this.service.textBoth(this.balance);
        }
    }

    public boolean isOpen() {
        return this.enabled.getAsBoolean();
    }

    /** Tells the player if not. */
    public boolean isAllowed(Player player) {
        if (!player.hasPermission(PERMISSION)) {
            this.messages.send(player, "common.no-permission");
            return false;
        }
        if (!this.mode.hasTrade(player)) {
            this.messages.send(player, this.mode.noTradeKey(player));
            return false;
        }
        if (isOpen()) return true;
        this.messages.send(player, "auction.disabled");
        return false;
    }

    /** Only if it is allowed and there is money; tells the player if not. On the player's thread, as {@code next}. */
    public void visit(Player player, Consumer<Visit> next) {
        if (!isAllowed(player)) return;
        Optional<MoneyService> service = this.money.get();
        if (service.isEmpty()) {
            this.messages.send(player, "auction.no-money");
            return;
        }
        this.windows.load(
                player,
                service.get().balance(player.getUniqueId()),
                balance -> next.accept(new Visit(service.get(), balance)));
    }
}
