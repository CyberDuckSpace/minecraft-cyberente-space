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
package de.datenente.cyberente.space.lucky;

import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.moon.station.BlockPos;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import java.util.function.LongSupplier;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

/**
 * The Lucky Blocks of the start island come back a minute after they were opened, as long as somebody is there: whoever has
 * lost everything can always begin again. All others are there once.
 */
final class LuckyRefill {

    static final long PAUSE_MILLIS = 60_000;
    private static final long PERIOD_TICKS = 60;
    private static final int VIEW = 48;

    private final TaskScheduler scheduler;
    private final BooleanSupplier enabled;
    private final LongSupplier clock;
    private final LuckyLook look;

    private record Spot(UUID world, BlockPos pos) {}

    /** When they were opened; not after a restart, then they come back at once. */
    private final Map<Spot, Long> opened = new ConcurrentHashMap<>();

    LuckyRefill(TaskScheduler scheduler, BooleanSupplier enabled, LongSupplier clock, LuckyLook look) {
        this.scheduler = scheduler;
        this.enabled = enabled;
        this.clock = clock;
        this.look = look;
    }

    void start() {
        this.scheduler.runGlobalTimer(task -> look(), PERIOD_TICKS, PERIOD_TICKS);
    }

    /** From any thread. */
    void opened(Block block) {
        BlockPos pos = StartIsland.pos(block);
        if (StartIsland.isSpot(pos)) {
            this.opened.put(new Spot(block.getWorld().getUID(), pos), this.clock.getAsLong());
        }
    }

    /** Whether it has been empty for long enough. */
    boolean isDue(UUID world, BlockPos pos) {
        Long since = this.opened.get(new Spot(world, pos));
        return since == null || this.clock.getAsLong() - since >= PAUSE_MILLIS;
    }

    private void look() {
        if (!this.enabled.getAsBoolean()) return;
        for (Player player : Bukkit.getOnlinePlayers()) this.scheduler.runOn(player, () -> lookAround(player), null);
    }

    private void lookAround(Player player) {
        World world = player.getWorld();
        Location place = player.getLocation();
        if (!LuckyGenerator.hasIslands(world) || Math.hypot(place.getX(), place.getZ()) > VIEW) return;
        for (BlockPos pos : StartIsland.SPOTS) {
            if (!isDue(world.getUID(), pos)) continue;
            Location spot = new Location(world, pos.x(), pos.y(), pos.z());
            this.scheduler.runAt(spot, () -> fill(spot.getBlock()));
        }
    }

    private void fill(Block spot) {
        // Somebody may have opened it since the look around
        if (!spot.isEmpty() || !isDue(spot.getWorld().getUID(), StartIsland.pos(spot))) return;
        this.look.place(spot);
        this.opened.remove(new Spot(spot.getWorld().getUID(), StartIsland.pos(spot)));
    }
}
