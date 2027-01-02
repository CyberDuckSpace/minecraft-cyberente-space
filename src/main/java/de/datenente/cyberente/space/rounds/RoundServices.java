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
package de.datenente.cyberente.space.rounds;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.money.MoneyService;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.stakes.Stakes;
import java.util.Collection;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.logging.Logger;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/**
 * What every round needs.
 *
 * @param stakes those of the server, asked once there are rounds
 * @param money what the stakes are paid with, empty while the money is switched off
 * @param things the own things of those who play with empty hands
 * @param online finds a player by his id
 */
public record RoundServices(
        Logger logger,
        TaskScheduler scheduler,
        Messages messages,
        Supplier<Stakes> stakes,
        Supplier<Optional<MoneyService>> money,
        RoundThings things,
        Function<UUID, @Nullable Player> online) {

    void tell(Collection<UUID> receivers, String key, Object... values) {
        onEach(receivers, player -> this.messages.send(player, key, values));
    }

    /** On the thread of each of them who is online. */
    void onEach(Collection<UUID> players, Consumer<Player> action) {
        for (UUID id : players) {
            Player player = this.online.apply(id);
            if (player != null) this.scheduler.runOn(player, () -> action.accept(player), null);
        }
    }
}
