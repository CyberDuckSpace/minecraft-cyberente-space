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

import de.datenente.cyberente.scheduler.TaskScheduler;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** A shot: a beam for Java players (block displays) and particles, which Bedrock players see too. */
public final class LaserBeam {

    static final long VISIBLE_TICKS = 12L;

    private static final float VIEW_RANGE = 4f;

    /** Without a length it has no direction. */
    private static final double SHORTEST = 0.01;

    /**
     * How it looks.
     *
     * @param core the bright line in the middle
     * @param glow what is around it
     * @param spacing between two particles (blocks)
     */
    public record Look(
            Material core,
            float coreWidth,
            Material glow,
            float glowWidth,
            Particle.DustOptions dust,
            double spacing,
            long visibleTicks) {}

    /** Of the lasers on the moon. */
    public static final Look MOON = new Look(
            Material.REDSTONE_BLOCK,
            0.12f,
            Material.RED_STAINED_GLASS,
            0.34f,
            new Particle.DustOptions(Color.fromRGB(0xFF2020), 1.6f),
            1.5,
            VISIBLE_TICKS);

    private LaserBeam() {}

    /** On the region of {@code from}. */
    public static void show(Location from, Location to, Look look, TaskScheduler scheduler) {
        Vector way = to.toVector().subtract(from.toVector());
        double length = way.length();
        if (length < SHORTEST) return;
        spawn(from, way, look.core(), look.coreWidth(), look.visibleTicks(), scheduler);
        spawn(from, way, look.glow(), look.glowWidth(), look.visibleTicks(), scheduler);

        Vector step = way.clone().normalize().multiply(look.spacing());
        Location point = from.clone();
        for (double done = 0; done < length; done += look.spacing()) {
            from.getWorld().spawnParticle(Particle.DUST, point, 1, 0, 0, 0, 0, look.dust(), true);
            point.add(step);
        }
    }

    /** Stretches a block display from its place along this way. */
    public static Transformation along(Vector way, float width) {
        Quaternionf rotation = LaserHead.rotationTo(way.toVector3f().normalize());
        return LaserHead.bar(rotation, new Vector3f(-width / 2, 0, -width / 2), width, (float) way.length());
    }

    private static void spawn(
            Location from, Vector way, Material material, float width, long ticks, TaskScheduler scheduler) {
        BlockDisplay beam = from.getWorld().spawn(from, BlockDisplay.class, display -> {
            display.setBlock(material.createBlockData());
            display.setTransformation(along(way, width));
            display.setBrightness(new Display.Brightness(15, 15));
            display.setViewRange(VIEW_RANGE);
            display.setPersistent(false);
        });
        scheduler.runOnLater(beam, beam::remove, null, ticks);
    }
}
