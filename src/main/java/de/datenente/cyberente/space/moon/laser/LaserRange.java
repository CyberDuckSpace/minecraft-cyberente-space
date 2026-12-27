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
package de.datenente.cyberente.space.moon.laser;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskHandle;
import de.datenente.cyberente.scheduler.TaskScheduler;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Player;

/**
 * Shows a player how far a laser reaches: a ring of light at its border and the distance to it. Only for the player who
 * switched it on, on their thread, and without looking at blocks: the border can be in another region.
 */
final class LaserRange {

    private static final long PERIOD_TICKS = 15;

    /** Blocks between two points of the ring. */
    private static final double SPACING = 3;

    static final int POINTS = (int) Math.ceil(2 * Math.PI * MoonLasers.RANGE / SPACING);

    /** Close to the player the ring is a wall, so hills do not hide it. */
    private static final double WALL_DISTANCE = 24;

    private static final int WALL_BOTTOM = -1;
    private static final int WALL_TOP = 7;
    private static final int WALL_STEP = 2;

    /** Further away than this from the border it is switched off. */
    private static final double FORGET_DISTANCE = 128;

    private static final Particle.DustOptions INSIDE = new Particle.DustOptions(Color.fromRGB(0x40FF90), 2f);
    private static final Particle.DustOptions OUTSIDE = new Particle.DustOptions(Color.fromRGB(0xFF5040), 2f);

    private final TaskScheduler scheduler;
    private final Messages messages;

    /** Whether a laser is still there; from any thread. */
    private final Predicate<LaserPos> exists;

    private final Map<UUID, Shown> shown = new ConcurrentHashMap<>();

    /** What a player sees at the moment. */
    private record Shown(LaserPos laser, TaskHandle task) {}

    LaserRange(TaskScheduler scheduler, Messages messages, Predicate<LaserPos> exists) {
        this.scheduler = scheduler;
        this.messages = messages;
        this.exists = exists;
    }

    /** Another laser replaces the one before. @return whether its range is shown now */
    boolean toggle(Player player, LaserPos laser) {
        UUID id = player.getUniqueId();
        Shown before = this.shown.remove(id);
        if (before != null) {
            before.task().cancel();
            if (before.laser().equals(laser)) return false;
        }
        TaskHandle task = this.scheduler.runOnTimer(
                player, handle -> tick(handle, player, laser), () -> this.shown.remove(id), 1, PERIOD_TICKS);
        if (task != null) this.shown.put(id, new Shown(laser, task));
        return true;
    }

    private void tick(TaskHandle task, Player player, LaserPos laser) {
        Location place = player.getLocation();
        double left = left(laser, place);
        if (!place.getWorld().getUID().equals(laser.world()) || left < -FORGET_DISTANCE || !this.exists.test(laser)) {
            this.shown.remove(player.getUniqueId());
            task.cancel();
            return;
        }
        player.sendActionBar(this.messages.text(
                left >= 0 ? "laser.range.inside" : "laser.range.outside", Math.round(Math.abs(left))));
        draw(player, place, laser, left >= 0 ? INSIDE : OUTSIDE);
    }

    /** Blocks to the border, negative outside. */
    static double left(LaserPos laser, Location place) {
        return MoonLasers.RANGE - Math.sqrt(laser.horizontalDistanceSquared(place.getX(), place.getZ()));
    }

    private static void draw(Player player, Location place, LaserPos laser, Particle.DustOptions color) {
        Location center = laser.center();
        for (int index = 0; index < POINTS; index++) {
            double angle = 2 * Math.PI * index / POINTS;
            double x = center.getX() + Math.cos(angle) * MoonLasers.RANGE;
            double z = center.getZ() + Math.sin(angle) * MoonLasers.RANGE;
            if (Math.hypot(x - place.getX(), z - place.getZ()) > WALL_DISTANCE) {
                light(player, x, center.getY() + 1, z, color);
                continue;
            }
            for (int up = WALL_BOTTOM; up <= WALL_TOP; up += WALL_STEP) light(player, x, place.getY() + up, z, color);
        }
    }

    private static void light(Player player, double x, double y, double z, Particle.DustOptions color) {
        // Forced: also seen from the middle of the area
        player.spawnParticle(Particle.DUST, x, y, z, 1, 0, 0, 0, 0, color, true);
    }
}
