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
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.race.room.RaceSettings;
import de.datenente.cyberente.space.race.times.TimedCourse;
import de.datenente.cyberente.space.race.track.Point;
import de.datenente.cyberente.space.race.track.Spot;
import de.datenente.cyberente.space.race.track.Track;
import de.datenente.cyberente.space.race.track.TrackBlueprint;
import de.datenente.cyberente.space.race.track.TrackPlan;
import de.datenente.cyberente.space.race.world.TrackSite;
import de.datenente.cyberente.space.race.world.TrackYard;
import de.datenente.cyberente.space.vehicles.car.LentCars;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/** A track for cars in the race world, built for one race and taken away after it. */
public final class TrackGround implements RaceGround {

    /** Before {@code /game race join} and the others. */
    public static final String COMMAND = "/game race";

    /** The same for all, so times can be compared; the vehicle settings of the server do not matter. */
    private static final LentCars.Kind CAR = new LentCars.Kind("sports", 80);

    private final TaskScheduler scheduler;
    private final TrackYard yard;
    private final TrackSite site;
    private final RaceSettings settings;
    private volatile @Nullable CompletableFuture<Track> drawn;

    private TrackGround(TaskScheduler scheduler, TrackYard yard, TrackSite site, RaceSettings settings) {
        this.scheduler = scheduler;
        this.yard = yard;
        this.site = site;
        this.settings = settings;
    }

    /** All of them in one yard. */
    public static RaceGrounds<RaceSettings> in(TaskScheduler scheduler, TrackYard yard) {
        return settings -> yard.take().map(site -> new TrackGround(scheduler, yard, site, settings));
    }

    // region The course
    @Override
    public CompletableFuture<Track> build() {
        TrackPlan plan = this.settings.plan().shuffled(ThreadLocalRandom.current());
        CompletableFuture<Track> drawing =
                CompletableFuture.supplyAsync(() -> TrackBlueprint.create(plan), this.scheduler::runAsync);
        this.drawn = drawing;
        return drawing.thenCompose(track -> this.yard.build(this.site, track).thenApply(ignored -> track));
    }

    @Override
    public CompletableFuture<Void> clear() {
        CompletableFuture<Track> drawing = this.drawn;
        if (drawing == null || drawing.isCompletedExceptionally()) {
            this.yard.giveBack(this.site);
            return CompletableFuture.completedFuture(null);
        }
        return drawing.thenCompose(track -> this.yard.remove(this.site, track));
    }

    @Override
    public int laps() {
        return this.settings.laps();
    }

    @Override
    public Optional<TimedCourse> course() {
        return this.settings.plan().course().map(course -> course);
    }
    // endregion

    // region Places
    @Override
    public Location place(Spot spot) {
        return this.site.place(spot);
    }

    @Override
    public Point point(Location place) {
        return this.site.point(place);
    }

    @Override
    public boolean isAway(Location place) {
        return place.getWorld() != this.site.world();
    }

    @Override
    public boolean isBelow(Location place) {
        return this.site.isBelow(place);
    }
    // endregion

    // region Look
    @Override
    public LentCars.Kind vehicle() {
        return CAR;
    }

    @Override
    public String buildingKey() {
        return "race.building";
    }

    @Override
    public String command() {
        return COMMAND;
    }

    @Override
    public RaceView view(Messages messages, Player driver) {
        return new RaceHud(messages, driver, laps());
    }
    // endregion
}
