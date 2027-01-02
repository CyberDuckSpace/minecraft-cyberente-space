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
package de.datenente.cyberente.space.town.pond;

import de.datenente.cyberente.space.vehicles.car.LentCar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * A large arrow in front of the eyes of a driver that turns to where they have to go. It rides along in their boat, and only they see
 * it. On the thread of the driver.
 */
final class PointingArrow {

    private static final float SCALE = 2.5f;

    /** From its seat in the boat to above the middle of the view. */
    private static final float HEIGHT = 1.9f;

    private static final float DISTANCE = 3f;

    /** A line of text is a quarter of a block high, and turns around its lower edge. */
    private static final float HALF_LINE = 0.125f * SCALE;

    private static final int TURN_TICKS = 2;

    private final Plugin plugin;
    private final Player driver;
    private @Nullable TextDisplay display;
    private @Nullable LentCar boat;

    PointingArrow(Plugin plugin, Player driver) {
        this.plugin = plugin;
        this.driver = driver;
    }

    /** @param now the boat they sit in; null hides it */
    void point(@Nullable LentCar now, Location target) {
        if (now == null) {
            remove();
            return;
        }
        float turn = turn(this.driver.getLocation(), target);
        if (this.display == null || !this.display.isValid() || this.boat != now) {
            remove();
            this.boat = now;
            this.display = spawn(now.location(), turn);
            now.carry(this.display);
            this.driver.showEntity(this.plugin, this.display);
            return;
        }
        this.display.setInterpolationDelay(0);
        this.display.setTransformation(transformation(turn));
    }

    private static TextDisplay spawn(Location place, float turn) {
        return place.getWorld().spawn(place, TextDisplay.class, made -> {
            made.setPersistent(false);
            made.setVisibleByDefault(false);
            made.text(Component.text("\u2b06", NamedTextColor.YELLOW));
            made.setBackgroundColor(Color.fromARGB(0));
            made.setBillboard(Display.Billboard.CENTER);
            made.setBrightness(new Display.Brightness(15, 15));
            made.setSeeThrough(true);
            made.setInterpolationDuration(TURN_TICKS);
            made.setTransformation(transformation(turn));
        });
    }

    /** To the right of where somebody looks (radians). */
    static float turn(Location viewer, Location target) {
        double yaw = Math.atan2(viewer.getX() - target.getX(), target.getZ() - viewer.getZ());
        return (float) (yaw - Math.toRadians(viewer.getYaw()));
    }

    static Transformation transformation(float turn) {
        Quaternionf rotation = new Quaternionf().rotationZ(-turn);
        Vector3f middle = rotation.transform(new Vector3f(0, HALF_LINE, 0));
        Vector3f place = new Vector3f(0, HEIGHT, -DISTANCE).sub(middle);
        return new Transformation(place, rotation, new Vector3f(SCALE), new Quaternionf());
    }

    void remove() {
        if (this.display != null) this.display.remove();
        this.display = null;
        this.boat = null;
    }
}
