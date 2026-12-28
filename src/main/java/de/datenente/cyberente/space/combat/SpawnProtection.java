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
package de.datenente.cyberente.space.combat;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;

/** The square around the spawn of the main world where only operators build: {@code spawn-protection} of the server. */
public final class SpawnProtection {
    private SpawnProtection() {}

    /** From any thread. */
    public static boolean covers(Location place) {
        World main = Bukkit.getWorlds().getFirst();
        return main.equals(place.getWorld()) && covers(main.getSpawnLocation(), Bukkit.getSpawnRadius(), place);
    }

    /** @param radius in blocks, 0 = no protection */
    static boolean covers(Location spawn, int radius, Location place) {
        int distance = Math.max(
                Math.abs(place.getBlockX() - spawn.getBlockX()), Math.abs(place.getBlockZ() - spawn.getBlockZ()));
        return radius > 0 && distance <= radius;
    }
}
