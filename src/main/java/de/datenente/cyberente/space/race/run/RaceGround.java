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
package de.datenente.cyberente.space.race.run;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.race.times.TimedCourse;
import de.datenente.cyberente.space.race.track.Point;
import de.datenente.cyberente.space.race.track.Spot;
import de.datenente.cyberente.space.race.track.Track;
import de.datenente.cyberente.space.vehicles.car.LentCars;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import org.bukkit.Location;
import org.bukkit.entity.Player;

/**
 * Where one race takes place: a track that is built for it, or a course that is always there. Whoever has one gives it back with
 * {@link #clear}. If nothing else is said, from any thread.
 */
public interface RaceGround {

    // region The course
    /** Draws the course and makes it ready; called once, when everybody has paid. */
    CompletableFuture<Track> build();

    /** Nobody is there any more: takes away what was built. Also if {@link #build} failed or was never called. */
    CompletableFuture<Void> clear();

    int laps();

    /** Best times are kept for it; empty if it is different every time. */
    Optional<TimedCourse> course();

    // endregion

    // region Places
    Location place(Spot spot);

    /** Where somebody is on the course, seen from above. */
    Point point(Location place);

    /** Whether somebody has left the ground, so they do not race any more. */
    boolean isAway(Location place);

    /** Whether somebody has fallen off and has to be put back. */
    boolean isBelow(Location place);

    // endregion

    // region Look
    /** What everybody drives. */
    LentCars.Kind vehicle();

    /** Told while the course is made ready. */
    String buildingKey();

    /** In front of {@code join}, {@code leave} and {@code reset}. */
    String command();

    /** What a driver sees of the race. */
    RaceView view(Messages messages, Player driver);
    // endregion
}
