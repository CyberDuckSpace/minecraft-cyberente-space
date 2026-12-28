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
package de.datenente.cyberente.space.moon;

import java.util.function.DoublePredicate;
import org.bukkit.Particle;
import org.bukkit.entity.Player;

/**
 * A border drawn as wall of dust around the height of the player, so neither hills nor flying high above the ground hide
 * it. Only that player sees it. Callers decide on the columns, and with that on the number of particles.
 */
public final class ParticleWall {

    /** Close to the player a border is a wall, further away it cannot be made out. */
    public static final double DISTANCE = 24;

    /** From the feet of the player. */
    private static final int BOTTOM = -1;

    private static final int TOP = 7;
    private static final int STEP = 2;

    public static final int POINTS_PER_COLUMN = (TOP - BOTTOM) / STEP + 1;

    /** Seen from far away, and lasts longer than small dust. */
    public static final float DUST_SIZE = 2f;

    private ParticleWall() {}

    /** On the thread of the player. */
    public static void column(Player player, double x, double z, Particle.DustOptions color) {
        column(player, x, z, color, height -> true);
    }

    /** @param inside whether the border is there at this height */
    public static void column(Player player, double x, double z, Particle.DustOptions color, DoublePredicate inside) {
        double feet = player.getLocation().getY();
        for (int up = BOTTOM; up <= TOP; up += STEP) {
            if (inside.test(feet + up)) light(player, x, feet + up, z, color);
        }
    }

    /** A single point, also seen with few particles in the settings. */
    public static void light(Player player, double x, double y, double z, Particle.DustOptions color) {
        player.spawnParticle(Particle.DUST, x, y, z, 1, 0, 0, 0, 0, color, true);
    }
}
