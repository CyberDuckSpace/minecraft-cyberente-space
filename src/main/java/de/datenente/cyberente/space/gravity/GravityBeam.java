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
package de.datenente.cyberente.space.gravity;

import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.combat.RegionRay;
import de.datenente.cyberente.space.moon.laser.LaserBeam;
import de.datenente.cyberente.space.sounds.SoundGroup;
import de.datenente.cyberente.space.tools.HandTool;
import java.util.List;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Vector;

/** The beam between a player and what their laser holds: a block display, and dust for Bedrock players. */
final class GravityBeam {

    private static final float WIDTH = 0.09f;
    private static final double DUST_SPACING = 0.8;
    private static final Particle.DustOptions DUST = new Particle.DustOptions(Color.fromRGB(0x4FE3FF), 0.9f);
    /** Of one that finds nothing to hold. */
    private static final LaserBeam.Look MISS = new LaserBeam.Look(
            Material.LIGHT_BLUE_CONCRETE, 0.04f, Material.LIGHT_BLUE_STAINED_GLASS, 0.11f, DUST, DUST_SPACING, 5L);

    private static final Display.Brightness BRIGHT = new Display.Brightness(15, 15);

    private final boolean folia;
    private final BlockDisplay beam;

    /** On the region of both. */
    GravityBeam(Location middle, Location eye, boolean folia) {
        this.folia = folia;
        this.beam = middle.getWorld().spawn(unturned(middle), BlockDisplay.class, display -> {
            display.setBlock(Material.LIGHT_BLUE_STAINED_GLASS.createBlockData());
            display.setTransformation(LaserBeam.along(way(middle, eye), WIDTH));
            display.setInterpolationDuration(HeavyBody.MOVE_TICKS);
            display.setTeleportDuration(HeavyBody.MOVE_TICKS);
            display.setBrightness(BRIGHT);
            display.setPersistent(false);
            display.getPersistentDataContainer().set(HeavyObjects.KEY, PersistentDataType.BOOLEAN, true);
        });
    }

    /** A short beam to the first wall or as far as the laser reaches. On the region of the eyes. */
    static void miss(Location eye, double reach, TaskScheduler scheduler) {
        Location muzzle = HandTool.muzzle(eye).toLocation(eye.getWorld());
        Location end = RegionRay.cast(eye, eye.getDirection(), reach, 0, entity -> false)
                .end();
        LaserBeam.show(muzzle, end, MISS, scheduler);
        SoundGroup.BEAMS.around(muzzle, Sound.BLOCK_BEACON_POWER_SELECT, SoundCategory.PLAYERS, 0.4f, 2f);
    }

    /** The way is one in the world. A display that looks where the object or monster looks would turn it once more. */
    static Location unturned(Location middle) {
        Location place = middle.clone();
        place.setYaw(0);
        place.setPitch(0);
        return place;
    }

    private static Vector way(Location middle, Location eye) {
        return HandTool.muzzle(eye).subtract(middle.toVector());
    }

    /** Every {@link HeavyBody#MOVE_TICKS}. */
    void show(Location middle, Location eye) {
        HeavyBody.move(this.beam, unturned(middle), this.folia);
        this.beam.setInterpolationDelay(0);
        this.beam.setTransformation(LaserBeam.along(way(middle, eye), WIDTH));
    }

    static void dust(Location middle, Location eye, List<Player> viewers) {
        if (viewers.isEmpty()) return;
        Vector way = way(middle, eye);
        int points = Math.max(1, (int) (way.length() / DUST_SPACING));
        for (int point = 0; point < points; point++) {
            Location place = middle.clone().add(way.clone().multiply((double) point / points));
            Particle.DUST
                    .builder()
                    .location(place)
                    .receivers(viewers)
                    .count(1)
                    .extra(0)
                    .data(DUST)
                    .spawn();
        }
    }

    void remove() {
        if (!this.beam.isDead()) this.beam.remove();
    }
}
