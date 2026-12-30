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

import de.datenente.cyberente.platform.BedrockPlayers;
import de.datenente.cyberente.scheduler.TaskScheduler;
import java.util.List;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * A shot that flies: a short bright bolt for Java players. Only the look; who is hit is decided when it is fired. Bedrock knows
 * no displays, there it is a line of particles.
 */
public final class LaserBolt {

    /** Blocks per tick. The damage is done at once, so it must not be late. */
    private static final double PACE = 8;

    /** Clients see a new display for a moment before it can move. */
    private static final long START_TICKS = 1;

    private static final float VIEW_RANGE = 4f;

    /** Without a length it has no direction. */
    private static final double SHORTEST = 0.01;

    /**
     * How it looks.
     *
     * @param core the bright middle
     * @param glow what is around it
     * @param length of the bolt (blocks)
     * @param dust for Bedrock
     * @param spacing between two particles (blocks)
     */
    public record Look(
            Material core,
            float coreWidth,
            Material glow,
            float glowWidth,
            float length,
            Particle.DustOptions dust,
            double spacing) {}

    private LaserBolt() {}

    /** On the region of {@code from}. */
    public static void show(Location from, Location to, Look look, TaskScheduler scheduler) {
        Vector way = to.toVector().subtract(from.toVector());
        double distance = way.length();
        if (distance < SHORTEST) return;
        spawn(from, way, look.core(), look.coreWidth(), look.length() * 0.8f, scheduler);
        spawn(from, way, look.glow(), look.glowWidth(), look.length(), scheduler);
        trail(from, way, look);
    }

    /** How long it flies. */
    static int ticks(double distance) {
        return Math.max(1, (int) Math.ceil(distance / PACE));
    }

    /**
     * The bolt on its way.
     *
     * @param length of the bolt; not longer than the way
     * @param done 0 = its end is at the start, 1 = its tip is at the end
     */
    static Transformation at(Vector way, float width, float length, float done) {
        float distance = (float) way.length();
        float size = Math.min(length, distance);
        Vector3f direction = way.toVector3f().normalize();
        Quaternionf rotation = LaserHead.rotationTo(direction);
        Vector3f corner = new Vector3f(-width / 2, done * (distance - size), -width / 2);
        return LaserHead.bar(rotation, corner, width, size);
    }

    /** It stays an entity of its first region, only its picture moves. */
    private static void spawn(
            Location from, Vector way, Material material, float width, float length, TaskScheduler scheduler) {
        // The view of who shoots would turn it as well
        Location place = from.clone();
        place.setRotation(0, 0);
        BlockDisplay bolt = from.getWorld().spawn(place, BlockDisplay.class, display -> {
            display.setBlock(material.createBlockData());
            display.setTransformation(at(way, width, length, 0));
            display.setBrightness(new Display.Brightness(15, 15));
            display.setViewRange(VIEW_RANGE);
            display.setPersistent(false);
        });
        int ticks = ticks(way.length());
        scheduler.runOnLater(
                bolt,
                () -> {
                    bolt.setInterpolationDelay(0);
                    bolt.setInterpolationDuration(ticks);
                    bolt.setTransformation(at(way, width, length, 1));
                },
                null,
                START_TICKS);
        scheduler.runOnLater(bolt, bolt::remove, null, START_TICKS + ticks);
    }

    private static void trail(Location from, Vector way, Look look) {
        World world = from.getWorld();
        List<Player> viewers = world.getPlayersSeeingChunk(from.getBlockX() >> 4, from.getBlockZ() >> 4).stream()
                .filter(BedrockPlayers::hasBedrockClient)
                .toList();
        if (viewers.isEmpty()) return;
        Vector step = way.clone().normalize().multiply(look.spacing());
        Location point = from.clone();
        for (double done = 0; done < way.length(); done += look.spacing()) {
            for (Player viewer : viewers) viewer.spawnParticle(Particle.DUST, point, 1, 0, 0, 0, 0, look.dust(), true);
            point.add(step);
        }
    }
}
