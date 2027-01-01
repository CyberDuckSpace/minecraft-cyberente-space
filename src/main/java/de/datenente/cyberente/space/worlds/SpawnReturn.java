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
package de.datenente.cyberente.space.worlds;

import de.datenente.cyberente.scheduler.TaskScheduler;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;

/** Brings players who fell out of a floating world back to its spawn, unhurt and only once per fall. */
public final class SpawnReturn {

    private final TaskScheduler scheduler;

    /** Players on their way back to the spawn; events come from several threads on Folia. */
    private final Set<UUID> rescued = ConcurrentHashMap.newKeySet();

    public SpawnReturn(TaskScheduler scheduler) {
        this.scheduler = scheduler;
    }

    /** Back to the spawn of the world: read on the global region, the teleport on the thread of the player. */
    public void rescue(Player player) {
        UUID id = player.getUniqueId();
        if (!this.rescued.add(id)) return;
        World world = player.getWorld();
        Runnable done = () -> this.rescued.remove(id);
        this.scheduler.runGlobal(() -> {
            Location spawn = world.getSpawnLocation().add(0.5, 0, 0.5);
            Runnable teleport = () -> {
                player.setFallDistance(0);
                // Folia moves nobody who rides something
                player.leaveVehicle();
                player.teleportAsync(spawn).whenComplete((arrived, error) -> done.run());
            };
            if (this.scheduler.runOn(player, teleport, done) == null) done.run();
        });
    }
}
