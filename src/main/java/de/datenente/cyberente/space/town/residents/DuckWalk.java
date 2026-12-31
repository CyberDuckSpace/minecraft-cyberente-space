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
package de.datenente.cyberente.space.town.residents;

import de.datenente.cyberente.space.town.TownLayout.Movement;
import de.datenente.cyberente.space.town.TownLayout.Spot;
import de.datenente.cyberente.space.town.TownPlace;
import de.datenente.cyberente.space.town.residents.Footing.Level;
import de.datenente.cyberente.space.town.residents.Routes.Leg;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.BiFunction;
import org.bukkit.Location;
import org.bukkit.util.Vector;

/**
 * Where a duck is on the ways of the town. The ways are straight and free, so nothing has to be searched in the blocks: it goes
 * from spot to spot and only asks how high the ground is. On the region of the duck.
 */
public final class DuckWalk {

    /** Between two steps. */
    public static final int STEP_TICKS = 2;

    /** Blocks in a tick. */
    static final double STROLL = 0.09;

    private static final double SWIM = 0.06;

    /** Up or down in one step. */
    private static final double MAX_CLIMB = 0.3;

    private final TownPlace town;
    private final Routes routes;
    private final double speed;
    private final BiFunction<Location, Double, Optional<Level>> ground;

    private final Deque<Leg> path = new ArrayDeque<>();
    private final Vector position;
    private String reached;
    private boolean swims;

    /**
     * @param start where it is now
     * @param speed blocks in a tick on foot
     */
    public DuckWalk(TownPlace town, Routes routes, Spot start, Location place, double speed) {
        this(town, routes, start, place, speed, (at, near) -> Footing.at(at.getWorld(), at.getX(), near, at.getZ()));
    }

    /** @param ground how high it is at a place, for somebody at a height */
    DuckWalk(
            TownPlace town,
            Routes routes,
            Spot start,
            Location place,
            double speed,
            BiFunction<Location, Double, Optional<Level>> ground) {
        this.town = town;
        this.routes = routes;
        this.speed = speed;
        this.ground = ground;
        this.reached = start.id();
        this.position = place.toVector();
    }

    /** @return false if no way leads there: then it stays */
    public boolean goTo(Spot target, Set<Movement> allowed) {
        Optional<List<Leg>> found = this.routes.find(this.reached, target.id(), allowed);
        found.ifPresent(legs -> {
            this.path.clear();
            this.path.addAll(legs);
        });
        return found.isPresent();
    }

    /** Goes only on to the next spot. */
    void stopSoon() {
        while (this.path.size() > 1) this.path.removeLast();
    }

    /** Back to the last spot. */
    void turnBack() {
        this.path.clear();
        this.routes.spot(this.reached).ifPresent(spot -> this.path.add(new Leg(spot, Movement.WALK)));
    }

    public boolean isOnTheWay() {
        return !this.path.isEmpty();
    }

    boolean swims() {
        return this.swims;
    }

    /** The last spot it was at. */
    public String reached() {
        return this.reached;
    }

    /** Where it goes right now. */
    Optional<Spot> next() {
        return Optional.ofNullable(this.path.peek()).map(Leg::to);
    }

    /** Where it should be. */
    Vector position() {
        return this.position.clone();
    }

    /** Goes on for {@link #STEP_TICKS}. */
    void step() {
        Leg leg = this.path.peek();
        Location goal = leg == null ? null : this.town.at(leg.to()).orElse(null);
        if (goal == null) return;
        double dx = goal.getX() - this.position.getX();
        double dz = goal.getZ() - this.position.getZ();
        double distance = Math.hypot(dx, dz);
        double length = (this.swims ? SWIM : this.speed) * STEP_TICKS;
        boolean arrives = distance <= length;
        double share = arrives ? 1 : length / distance;
        this.position.setX(this.position.getX() + dx * share);
        this.position.setZ(this.position.getZ() + dz * share);
        if (arrives) {
            this.path.remove();
            this.reached = leg.to().id();
        }
    }

    /** Follows the ground, also while it stands: the last step may have been too high. */
    void settle(Location here) {
        Location place = here.clone();
        place.setX(this.position.getX());
        place.setZ(this.position.getZ());
        this.ground.apply(place, this.position.getY()).ifPresent(level -> {
            double climb = level.height() - this.position.getY();
            this.position.setY(this.position.getY() + Math.clamp(climb, -MAX_CLIMB, MAX_CLIMB));
            this.swims = level.isWater();
        });
    }
}
