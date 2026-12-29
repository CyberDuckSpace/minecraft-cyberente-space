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
package de.datenente.cyberente.space.life;

import de.datenente.cyberente.space.missions.Planet;
import de.datenente.cyberente.space.moon.MoonSides;
import java.util.function.BooleanSupplier;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Enemy;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.CreatureSpawnEvent.SpawnReason;

/**
 * The sky of the moon is always dark, so monsters could appear everywhere. By themselves they come only on the night side, and
 * only a few at a time. Missions, commands and spawners are not touched.
 */
final class MoonMonsters implements Listener {

    private static final double CROWD_RADIUS = 48;
    private static final int REGION_CHUNKS = 3;

    private final int maxNear;
    private final BooleanSupplier enabled;

    /** @param maxNear no new ones with this many around */
    MoonMonsters(int maxNear, BooleanSupplier enabled) {
        this.maxNear = maxNear;
        this.enabled = enabled;
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onSpawn(CreatureSpawnEvent event) {
        if (event.getSpawnReason() != SpawnReason.NATURAL || !(event.getEntity() instanceof Enemy)) return;
        Location place = event.getLocation();
        if (Planet.of(place.getWorld()).orElse(null) != Planet.MOON || !this.enabled.getAsBoolean()) return;
        if (MoonSides.isDaySide(place.getBlockX()) || isCrowded(place)) event.setCancelled(true);
    }

    /** What belongs to another region cannot be counted, so there are none. */
    private boolean isCrowded(Location place) {
        return !Bukkit.isOwnedByCurrentRegion(place, REGION_CHUNKS)
                || place.getNearbyEntitiesByType(Enemy.class, CROWD_RADIUS).size() >= this.maxNear;
    }
}
