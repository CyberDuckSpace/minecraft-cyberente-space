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
package de.datenente.cyberente.space.scoreboard;

import de.datenente.cyberente.money.MoneyService;
import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import org.jspecify.annotations.Nullable;

/**
 * The money of the players with a sidebar, as last read from the database. Reading happens now and then in the background,
 * never for a line of the sidebar.
 */
final class Balances {

    private final Supplier<Optional<MoneyService>> money;
    private final Map<UUID, Long> known = new ConcurrentHashMap<>();
    /** One question per player at a time: a slow database must not pile them up. */
    private final Set<UUID> asking = ConcurrentHashMap.newKeySet();

    /** @param money empty while the money is switched off */
    Balances(Supplier<Optional<MoneyService>> money) {
        this.money = money;
    }

    /** {@code 1.234 Space Coins}, or null if there is no money or it is not known yet. */
    @Nullable String text(UUID player) {
        Long amount = this.known.get(player);
        if (amount == null) return null;
        return this.money.get().map(service -> service.format(amount)).orElse(null);
    }

    /** Reads these players again and forgets all others. A player who cannot be read keeps what was known. */
    void refresh(Collection<UUID> players) {
        this.known.keySet().retainAll(players);
        players.forEach(this::read);
    }

    void read(UUID player) {
        MoneyService service =
                this.money.get().filter(MoneyService::isAvailable).orElse(null);
        if (service == null || !this.asking.add(player)) return;
        // The money service logs what went wrong
        service.balance(player).whenComplete((amount, error) -> {
            this.asking.remove(player);
            if (error == null) this.known.put(player, amount);
        });
    }
}
