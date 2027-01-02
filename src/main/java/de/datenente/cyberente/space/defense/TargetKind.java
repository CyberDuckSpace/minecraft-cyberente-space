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
package de.datenente.cyberente.space.defense;

import java.util.Optional;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;

/**
 * Something a defense laser can shoot at. A new kind is one class, added with {@link DefenseModule#add}: then it is in the
 * menu of each laser.
 */
public interface TargetKind {

    /** Saved in the lasers, never changes. */
    String id();

    /** Messages for the menu. */
    String nameKey();

    String hintKey();

    Material icon();

    /** Whether the lasers of the stations in this world shoot at it; nobody can change that. */
    boolean isForStations(World world);

    /** Whether a laser that was just placed shoots at it. */
    boolean isUsual();

    /** Whether it is so fast that the lasers have to look for it all the time. */
    default boolean isFast() {
        return false;
    }

    /** What this laser can shoot at now, the closest first. On the region of the laser, like the shot. */
    Optional<Target> find(LaserPost laser);

    /** Somebody or something in sight. */
    interface Target {

        /** Where it is at the moment. */
        Location place();

        /** It may be gone by now: then nothing happens. */
        void shoot();
    }
}
