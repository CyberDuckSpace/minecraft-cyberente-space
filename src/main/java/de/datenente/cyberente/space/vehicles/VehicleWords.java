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
package de.datenente.cyberente.space.vehicles;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * Which words {@code /vehicle} offers to whom: a driver only sees what their vehicle can do. The server builds the commands of
 * a player on another thread, which must not look for their vehicle.
 */
final class VehicleWords {

    private final Map<UUID, Set<String>> drivers = new ConcurrentHashMap<>();

    /** Everybody else sees all of them; the command says what they need. */
    boolean offers(CommandSender sender, String word) {
        if (!(sender instanceof Player player)) return true;
        Set<String> words = this.drivers.get(player.getUniqueId());
        return words == null || words.contains(word);
    }

    void got(Player driver, Set<String> words) {
        if (!Set.copyOf(words).equals(this.drivers.put(driver.getUniqueId(), Set.copyOf(words))))
            driver.updateCommands();
    }

    void lost(Player driver) {
        if (this.drivers.remove(driver.getUniqueId()) != null) driver.updateCommands();
    }
}
