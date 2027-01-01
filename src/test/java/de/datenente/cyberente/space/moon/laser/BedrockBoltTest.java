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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.datenente.cyberente.space.moon.laser.BedrockBolt.Signal;
import de.datenente.cyberente.updater.Version;
import io.papermc.paper.math.Rotations;
import org.bukkit.Location;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class BedrockBoltTest {

    /** What Geyser makes of the leg (ArmorStandEntity): whole degrees, two digits each. */
    private static int skinId(Rotations leg) {
        return (int) leg.x() % 100 * 10000 + (int) leg.y() % 100 * 100 + (int) leg.z() % 100;
    }

    /** What the server sends of a turn, and Geyser reads. */
    private static double sent(float yaw) {
        return (byte) Math.floor(yaw * 256 / 360) * 360 / 256.0;
    }

    /** The resource pack reads it like this, see state() in scripts/generate_bolts.py. */
    private static Vector read(Signal signal) {
        int code = skinId(signal.leg()) % 10000;
        double pitch = Math.floor(code / 16.0) * 0.5 - 90;
        double yaw = sent(signal.yaw()) + (code % 16 + 0.5) * 0.087890625;
        return new Location(null, 0, 0, 0, (float) yaw, (float) pitch).getDirection();
    }

    @ParameterizedTest
    @CsvSource({
        "0, 0, 32",
        "20, 3, -11",
        "-17.3, -25, 0.4",
        "3, 40, 2",
        "-50, 8, 61",
        "0.5, 0.1, 0.4",
        "0, -70, 0",
        "0, 70, 0",
        "-1, 0, 0",
        "1, 0, 0",
        "-0.001, 0, -30",
        "0.001, 0, -30"
    })
    void thePackReadsTheSameWay(double x, double y, double z) {
        Vector way = new Vector(x, y, z);
        Signal signal = Signal.of(way);
        double length = way.length();
        assertEquals(Math.max(1, length), skinId(signal.leg()) / 10000, 0.51, "length");
        // At the end of the way it is less than a block beside it
        double beside = read(signal).distance(way.clone().normalize());
        assertTrue(beside * length / 2 < 0.25, "off by " + beside);
    }

    @Test
    void everyDirectionFits() {
        for (int yaw = -180; yaw < 540; yaw++) {
            for (int pitch = -90; pitch <= 90; pitch += 3) {
                Vector way =
                        new Location(null, 0, 0, 0, yaw, pitch).getDirection().multiply(300);
                Signal signal = Signal.of(way);
                Rotations leg = signal.leg();
                assertEquals(99, (int) leg.x());
                assertTrue(leg.y() > 0 && leg.y() < 100 && leg.z() > 0 && leg.z() < 100, "leg " + leg);
                assertEquals(0, read(signal).distance(way.normalize()), 0.006, yaw + " " + pitch);
            }
        }
    }

    @Test
    void onlyPacksThatHaveIt() {
        assertFalse(LaserBolts.isIn(Version.of(6, 4, 0)));
        assertTrue(LaserBolts.isIn(Version.of(6, 5, 0)));
        assertTrue(LaserBolts.isIn(Version.of(7, 0, 0)));
    }
}
