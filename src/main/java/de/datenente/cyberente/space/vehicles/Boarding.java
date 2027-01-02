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

import de.datenente.cyberente.scheduler.TaskScheduler;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Pig;
import org.bukkit.entity.Player;

/** Puts players on the seats of vehicles and beside the vehicle when they get out. On the region of the vehicle. */
public final class Boarding {

    /** Whoever is further away from the exit did not just get out, but was teleported. */
    static final double MAX_EXIT_DISTANCE = 5;

    private final TaskScheduler scheduler;

    /** Players being put on a seat right now, see {@link #isBoarding}. */
    private final Set<UUID> boarding = ConcurrentHashMap.newKeySet();

    Boarding(TaskScheduler scheduler) {
        this.scheduler = scheduler;
    }

    /** @return whether the player sits there now */
    public boolean seat(Player player, Pig seat) {
        this.boarding.add(player.getUniqueId());
        try {
            return seat.addPassenger(player);
        } finally {
            this.boarding.remove(player.getUniqueId());
        }
    }

    /** Whether this player is being seated right now: nobody else may get onto the seats. */
    boolean isBoarding(Entity entity) {
        return this.boarding.contains(entity.getUniqueId());
    }

    /** After the dismount; not if they died or were teleported. */
    void standAt(Player player, Location exit) {
        this.scheduler.runOn(
                player,
                () -> {
                    Location now = player.getLocation();
                    if (player.isDead() || player.isInsideVehicle() || now.getWorld() != exit.getWorld()) return;
                    if (now.distanceSquared(exit) > MAX_EXIT_DISTANCE * MAX_EXIT_DISTANCE) return;
                    exit.setYaw(now.getYaw());
                    exit.setPitch(now.getPitch());
                    player.teleportAsync(exit);
                },
                null);
    }
}
