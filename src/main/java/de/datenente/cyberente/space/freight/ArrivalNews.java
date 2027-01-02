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
import de.datenente.cyberente.money.MoneyService;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.payments.Cashier;
import de.datenente.cyberente.space.storage.StationBases;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

/** Tells customers that their goods have arrived by themselves: at once, or when they come back. */
final class ArrivalNews implements Listener {

    private final TaskScheduler scheduler;
    private final Messages messages;
    private final ArrivalDatabase database;
    private final Cashier cashier;
    private final StationBases bases;

    ArrivalNews(
            TaskScheduler scheduler, Messages messages, ArrivalDatabase database, Cashier cashier, StationBases bases) {
        this.scheduler = scheduler;
        this.messages = messages;
        this.database = database;
        this.cashier = cashier;
        this.bases = bases;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        tell(event.getPlayer());
    }

    /** Waits in the database if the player is not here. From any thread. */
    void tell(UUID customer) {
        this.scheduler.runGlobal(() -> {
            Player player = Bukkit.getPlayer(customer);
            if (player != null) tell(player);
        });
    }

    private void tell(Player player) {
        MoneyService service = this.cashier.money().orElse(null);
        if (service == null) return;
        this.database
                .news(player.getUniqueId())
                .thenAccept(news -> news.forEach(one -> this.messages.send(
                        player,
                        "freight.arrived-alone",
                        this.bases.find(one.base()).name(),
                        service.text(one.refund()))));
    }
}
