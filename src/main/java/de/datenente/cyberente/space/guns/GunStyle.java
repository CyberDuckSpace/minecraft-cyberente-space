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
package de.datenente.cyberente.space.guns;

import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.moon.laser.LaserBeam;
import java.util.List;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.SoundCategory;

/** How a {@link LaserShot} looks and sounds. */
public enum GunStyle {
    LASER_GUN(
            new LaserBeam.Look(
                    Material.LIME_CONCRETE,
                    0.05f,
                    Material.LIME_STAINED_GLASS,
                    0.13f,
                    new Particle.DustOptions(Color.fromRGB(0x5BFF3C), 0.7f),
                    0.7,
                    4L),
            new Noise("minecraft:entity.blaze.shoot", 0.6f, 2f)),
    /** Thicker and longer to see. Fewer particles for each block, because it reaches further. */
    LASER_RIFLE(
            new LaserBeam.Look(
                    Material.LIME_CONCRETE,
                    0.1f,
                    Material.LIME_STAINED_GLASS,
                    0.26f,
                    new Particle.DustOptions(Color.fromRGB(0x5BFF3C), 1.1f),
                    1.2,
                    7L),
            new Noise("minecraft:entity.blaze.shoot", 0.5f, 1.1f),
            // Of the resource pack; without it only the other one is heard
            new Noise("cyberente:gun.laser_rifle", 1f, 1f));

    private record Noise(String sound, float volume, float pitch) {}

    private final LaserBeam.Look beam;
    private final List<Noise> noises;

    GunStyle(LaserBeam.Look beam, Noise... noises) {
        this.beam = beam;
        this.noises = List.of(noises);
    }

    /** On the region of the muzzle. */
    void show(Location muzzle, Location end, TaskScheduler scheduler) {
        LaserBeam.show(muzzle, end, this.beam, scheduler);
        for (Noise noise : this.noises) {
            muzzle.getWorld().playSound(muzzle, noise.sound(), SoundCategory.PLAYERS, noise.volume(), noise.pitch());
        }
    }
}
