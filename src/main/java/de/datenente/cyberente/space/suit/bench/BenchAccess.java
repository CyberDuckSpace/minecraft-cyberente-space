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
import de.datenente.cyberente.space.suit.SuitCommand;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import org.bukkit.Location;
import org.bukkit.entity.Player;

/** Who may work at a bench. Windows can stay open for long, so it is asked again for every step. */
final class BenchAccess {

    private static final double REACH = 8;

    private final Messages messages;
    private final BooleanSupplier enabled;

    BenchAccess(Messages messages, BooleanSupplier enabled) {
        this.messages = messages;
        this.enabled = enabled;
    }

    /** Tells the player why not. */
    boolean allows(Player player, Location bench) {
        Optional<String> problem = problem(player, bench);
        problem.ifPresent(key -> this.messages.send(player, key));
        return problem.isEmpty();
    }

    /** The message why not. */
    Optional<String> problem(Player player, Location bench) {
        if (!player.hasPermission(SuitCommand.PERMISSION)) return Optional.of("common.no-permission");
        if (!this.enabled.getAsBoolean()) return Optional.of("suit.bench.disabled");
        boolean isNear =
                player.getWorld() == bench.getWorld() && player.getLocation().distanceSquared(bench) <= REACH * REACH;
        return isNear && !player.isDead() ? Optional.empty() : Optional.of("suit.bench.too-far");
    }
}
