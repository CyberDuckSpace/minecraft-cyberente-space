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
package de.datenente.cyberente.space.tutorial;

import de.datenente.cyberente.camera.CameraFrame;
import de.datenente.cyberente.camera.CameraPath;
import de.datenente.cyberente.space.lobby.TutorialSpot;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.util.Vector;

/** The flights of the tutorial through the Space Station. Each ends in the eyes of the player, so he takes over without a jump. */
final class StationFlights {

    private static final double BEHIND = 4;
    private static final double ABOVE = 0.9;

    private static final Vector STATION = new Vector(0.5, 104, 0.5);
    private static final Vector TRAINING = new Vector(32.5, 104, -31.5);
    private static final Vector BASES = new Vector(-31.5, 104, -31.5);

    /** Once around everything, from far away to its middle. */
    static final CameraPath AROUND_THE_STATION = new CameraPath(aroundTheStation());

    /** From outside: the whole station is behind the hall. */
    static final CameraPath INTO_THE_TRAINING = new CameraPath(List.of(
            CameraFrame.looking(0, new Vector(66, 122, -66), TRAINING),
            CameraFrame.looking(50, new Vector(46, 112, -44), TRAINING),
            behind(50, TutorialSpot.MOON_GROUND),
            inTheEyes(40, TutorialSpot.MOON_GROUND)));

    /** Through the dome, past the globe to the models of the planets. */
    static final CameraPath INTO_THE_BASES = new CameraPath(List.of(
            CameraFrame.looking(0, new Vector(-8, 122, -8), BASES),
            CameraFrame.looking(50, new Vector(-24, 109, -26), TutorialSpot.MARS_MODEL.view()),
            behind(60, TutorialSpot.MOON_MODEL),
            inTheEyes(40, TutorialSpot.MOON_MODEL)));

    private StationFlights() {}

    private static CameraFrame inTheEyes(int ticks, TutorialSpot spot) {
        return CameraFrame.looking(ticks, spot.eyes(), spot.view());
    }

    /** Over the shoulder of who stands there: he sees himself from behind. */
    private static CameraFrame behind(int ticks, TutorialSpot spot) {
        Vector back = spot.eyes().subtract(spot.view()).setY(0).normalize().multiply(BEHIND);
        return CameraFrame.looking(ticks, spot.eyes().add(back).add(new Vector(0, ABOVE, 0)), spot.eyes());
    }

    private static List<CameraFrame> aroundTheStation() {
        List<CameraFrame> frames = new ArrayList<>();
        for (int degrees = 25; degrees <= 225; degrees += 40) {
            double angle = Math.toRadians(degrees);
            double part = (degrees - 25) / 200.0;
            double radius = 70 - 20 * part;
            Vector place = new Vector(radius * Math.cos(angle), 142 - 18 * part, radius * Math.sin(angle));
            frames.add(CameraFrame.looking(frames.isEmpty() ? 0 : 40, place, STATION));
        }
        frames.add(behind(60, TutorialSpot.ORION));
        frames.add(inTheEyes(40, TutorialSpot.ORION));
        return frames;
    }
}
