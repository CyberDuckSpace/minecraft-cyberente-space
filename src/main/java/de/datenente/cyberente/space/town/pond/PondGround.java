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

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.race.run.RaceGround;
import de.datenente.cyberente.space.race.run.RaceView;
import de.datenente.cyberente.space.race.times.TimedCourse;
import de.datenente.cyberente.space.race.track.Point;
import de.datenente.cyberente.space.race.track.Spot;
import de.datenente.cyberente.space.race.track.Track;
import de.datenente.cyberente.space.town.times.PondTimes;
import de.datenente.cyberente.space.vehicles.car.LentCars;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;

/** The pond for a race: nothing has to be built, and boats do not bump into each other, so several races fit on it at once. */
record PondGround(World world, PondPlace pond, int laps, PondViews views) implements RaceGround {

    @Override
    public CompletableFuture<Track> build() {
        return CompletableFuture.completedFuture(this.pond.course().track());
    }

    @Override
    public CompletableFuture<Void> clear() {
        return CompletableFuture.completedFuture(null);
    }

    @Override
    public Optional<TimedCourse> course() {
        return Optional.of(PondTimes.COURSE);
    }

    @Override
    public Location place(Spot spot) {
        return this.pond.place(this.world, spot);
    }

    @Override
    public Point point(Location place) {
        return this.pond.point(place);
    }

    @Override
    public boolean isAway(Location place) {
        return !this.pond.town().isInside(place);
    }

    /** Whoever falls into the water swims back to their boat. */
    @Override
    public boolean isBelow(Location place) {
        return false;
    }

    @Override
    public LentCars.Kind vehicle() {
        return DuckBoat.KIND;
    }

    @Override
    public String buildingKey() {
        return "town.race.soon";
    }

    @Override
    public String command() {
        return PondRaces.COMMAND;
    }

    @Override
    public RaceView view(Messages messages, Player driver) {
        return this.views.race(driver, this.pond, this.laps);
    }
}
