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
package de.datenente.cyberente.space.town.inventions;

import de.datenente.cyberente.space.race.world.RaceGenerator;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;

/**
 * Where inventions work: everywhere but in races.
 *
 * @param enabled whether there is Quakenburg at all
 * @param hidden whether somebody is invisible: nothing may give them away
 */
public record InventionRules(BooleanSupplier enabled, Predicate<Player> hidden) {

    /** On the player's thread. */
    boolean work(Player player) {
        return this.enabled.getAsBoolean()
                && !player.isDead()
                && player.getGameMode() != GameMode.SPECTATOR
                && !RaceGenerator.isRaceWorld(player.getWorld());
    }

    boolean isHidden(Player player) {
        return this.hidden.test(player);
    }
}
