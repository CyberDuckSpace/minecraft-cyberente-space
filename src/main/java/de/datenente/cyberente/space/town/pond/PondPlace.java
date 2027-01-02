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

import de.datenente.cyberente.space.race.track.Gate;
import de.datenente.cyberente.space.race.track.Point;
import de.datenente.cyberente.space.race.track.Spot;
import de.datenente.cyberente.space.town.TownPlace;
import java.util.List;
import java.util.Optional;
import org.bukkit.Location;
import org.bukkit.World;

/** The {@link PondCourse} of one town in its world. From any thread. */
public record PondPlace(TownPlace town, PondCourse course) {

    public static Optional<PondPlace> of(TownPlace town) {
        return PondCourse.of(town.layout()).map(course -> new PondPlace(town, course));
    }

    /** Seen from above. */
    public Point point(Location place) {
        return new Point(
                place.getX() - this.town.middle().x(),
                place.getZ() - this.town.middle().z());
    }

    public Location place(World world, Spot spot) {
        Location place = above(world, spot.at(), spot.y());
        place.setYaw(spot.yaw());
        return place;
    }

    /** @param height over the ground of the town */
    Location above(World world, Point point, double height) {
        return new Location(
                world,
                this.town.middle().x() + point.x(),
                this.town.middle().y() + height,
                this.town.middle().z() + point.z());
    }

    /** The two buoys of a gate. */
    static List<Point> buoys(Gate gate) {
        Spot middle = gate.spot();
        return List.of(
                middle.at().ahead(middle.heading(), 0, gate.halfWidth()),
                middle.at().ahead(middle.heading(), 0, -gate.halfWidth()));
    }
}
