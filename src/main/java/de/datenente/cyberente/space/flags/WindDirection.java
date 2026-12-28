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
package de.datenente.cyberente.space.flags;

import java.util.List;
import java.util.Random;

/**
 * Where the wind of a world blows to (pure math, no Bukkit dependency). It follows from the world and its game time
 * alone: all flags of a world agree, nothing has to be saved and it goes on after a restart where it was.
 *
 * <p>A few slow swings of different length around a direction of the world, together more than half a turn to each side.
 */
public final class WindDirection {

    /** @param degrees how far it swings to each side */
    private record Swing(double degrees, double seconds) {}

    private static final List<Swing> SWINGS = List.of(new Swing(120, 2400), new Swing(60, 1020), new Swing(10, 300));

    private static final double TICKS_PER_SECOND = 20.0;

    private WindDirection() {}

    /**
     * The direction as an angle for a rotation around the vertical axis, like {@link FlagData#baseAngle()}: the wind blows
     * to {@code (cos angle, −sin angle)}.
     *
     * @param gameTime ticks since the world was made; unlike the time of day no command makes it jump
     */
    public static double at(String world, long gameTime) {
        Random random = new Random(world.hashCode());
        double seconds = gameTime / TICKS_PER_SECOND;
        double angle = fullTurn(random);
        for (Swing swing : SWINGS) {
            double phase = 2 * Math.PI * seconds / swing.seconds() + fullTurn(random);
            angle += Math.toRadians(swing.degrees()) * Math.sin(phase);
        }
        return angle;
    }

    /** The most the direction changes, in radians per second. */
    static double maxSpeed() {
        return SWINGS.stream()
                .mapToDouble(swing -> Math.toRadians(swing.degrees()) * 2 * Math.PI / swing.seconds())
                .sum();
    }

    private static double fullTurn(Random random) {
        return random.nextDouble() * 2 * Math.PI;
    }
}
