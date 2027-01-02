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

import de.datenente.cyberente.space.moon.laser.LaserBolt;
import de.datenente.cyberente.space.moon.laser.LaserBolts;
import de.datenente.cyberente.space.sounds.SoundGroup;
import java.util.List;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.SoundCategory;

/** How a {@link LaserShot} looks and sounds. */
public enum GunStyle {
    LASER_GUN(
            new LaserBolt.Look(
                    Material.LIME_CONCRETE,
                    0.07f,
                    Material.LIME_STAINED_GLASS,
                    0.15f,
                    1.3f,
                    "laser_bolt",
                    new Particle.DustOptions(Color.fromRGB(0x5BFF3C), 0.7f),
                    0.7),
            new Noise("minecraft:entity.blaze.shoot", 0.6f, 2f)),
    /** Short and thin, and quieter, because there are so many. */
    LASER_SMG(
            new LaserBolt.Look(
                    Material.LIME_CONCRETE,
                    0.05f,
                    Material.LIME_STAINED_GLASS,
                    0.11f,
                    0.9f,
                    "laser_bolt",
                    new Particle.DustOptions(Color.fromRGB(0x5BFF3C), 0.5f),
                    1.2),
            new Noise("minecraft:entity.blaze.shoot", 0.35f, 2f),
            new Noise("minecraft:entity.firework_rocket.blast", 0.3f, 2f)),

    /** Thicker and longer. Fewer particles for each block, because it reaches further. */
    LASER_RIFLE(
            new LaserBolt.Look(
                    Material.LIME_CONCRETE,
                    0.13f,
                    Material.LIME_STAINED_GLASS,
                    0.28f,
                    2.4f,
                    "laser_bolt_rifle",
                    new Particle.DustOptions(Color.fromRGB(0x5BFF3C), 1.1f),
                    1.2),
            new Noise("minecraft:entity.blaze.shoot", 0.5f, 1.1f),
            // Of the resource pack; without it only the other one is heard
            new Noise("cyberente:gun.laser_rifle", 1f, 1f));

    private record Noise(String sound, float volume, float pitch) {}

    private final LaserBolt.Look bolt;
    private final List<Noise> noises;

    GunStyle(LaserBolt.Look bolt, Noise... noises) {
        this.bolt = bolt;
        this.noises = List.of(noises);
    }

    /** On the region of the muzzle. */
    void show(Location muzzle, Location end, LaserBolts bolts) {
        bolts.show(muzzle, end, this.bolt);
        for (Noise noise : this.noises) {
            SoundGroup.WEAPONS.around(muzzle, noise.sound(), SoundCategory.PLAYERS, noise.volume(), noise.pitch());
        }
    }
}
