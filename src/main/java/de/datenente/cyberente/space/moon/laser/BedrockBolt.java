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
import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.combat.RegionRay;
import de.datenente.cyberente.space.vehicles.bedrock.BedrockStand;
import de.datenente.cyberente.utils.CustomItem;
import io.papermc.paper.math.Rotations;
import java.util.List;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.Vector;

/**
 * A {@link LaserBolt} for Bedrock, where displays cannot be seen: one armor stand that stays where it is and wears a model of the
 * resource pack, which flies by itself. It is in the middle of the way, as the game only draws what it finds in front of the eyes.
 *
 * <p>How long and how steep the way is tells its left leg, as with rockets ({@code scripts/generate_bolts.py} of the resource pack
 * has the same numbers).
 */
final class BedrockBolt {

    /** An entity can only be turned in these steps, too rough for a long way; the rest is in the signal. */
    static final double TURN = 360 / 256.0;

    /** Parts of a {@link #TURN}. */
    static final int PARTS = 16;

    /** Steps of the pitch for each degree, from straight up. */
    private static final int PITCH_STEPS = 2;

    private static final int DIGITS = 100;

    /** In the middle of a degree, so it does not matter how Geyser rounds. */
    private static final double HALF = 0.5;

    /** The flight begins when a client gets it, which is later than here. */
    private static final long SPARE_TICKS = 5;

    private BedrockBolt() {}

    /**
     * What the stand tells.
     *
     * @param yaw how it is turned (degrees)
     * @param length of the way (blocks)
     * @param code the direction, for two angles
     */
    record Signal(float yaw, int length, int code) {

        static Signal of(Vector way) {
            Location look = new Location(null, 0, 0, 0).setDirection(way);
            double turns = Math.floorMod((long) Math.floor(look.getYaw() / TURN * PARTS), 256L * PARTS);
            int step = (int) turns / PARTS;
            int part = (int) turns % PARTS;
            int pitch = (int) Math.round((look.getPitch() + 90) * PITCH_STEPS);
            int length = Math.clamp(Math.round(way.length()), 1, DIGITS - 1);
            // A bit more than the step, or it could be rounded down to the one before
            return new Signal((float) ((step + 0.1) * TURN), length, pitch * PARTS + part);
        }

        Rotations leg() {
            return Rotations.ofDegrees(this.length + HALF, this.code / DIGITS + HALF, this.code % DIGITS + HALF);
        }
    }

    /**
     * On the region of {@code from}.
     *
     * @return false if the middle of the way belongs to another region, then nobody sees anything
     */
    static boolean fly(
            Location from, Vector way, String model, List<Player> viewers, Plugin plugin, TaskScheduler scheduler) {
        World world = from.getWorld();
        Signal signal = Signal.of(way);
        Location middle = from.clone().add(way.clone().multiply(0.5));
        middle.setRotation(signal.yaw(), 0);
        if (!RegionRay.isHere(world, BoundingBox.of(middle, 1, 1, 1))) return false;
        ItemStack item = CustomItem.of(Material.PAPER)
                .itemModel(SpaceKeys.of(model).asString())
                .asItemStack();
        ArmorStand stand = BedrockStand.spawn(world, middle, item, hidden -> {
            hidden.setVisibleByDefault(false);
            hidden.setLeftLegRotations(signal.leg());
        });
        for (Player viewer : viewers) viewer.showEntity(plugin, stand);
        scheduler.runOnLater(stand, stand::remove, null, LaserBolt.ticks(way.length()) + SPARE_TICKS);
        return true;
    }
}
