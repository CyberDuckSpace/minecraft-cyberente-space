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

import de.datenente.cyberente.space.town.residents.Footing.Level;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import org.bukkit.util.Vector;

/**
 * Where the chicks of a mother are: in a row on the very way she has gone, or around her while she sleeps. Nothing is searched in
 * the blocks. When she turns back, they wait until she has come past and make room for her, then they follow again. Knows no world;
 * on the region of the mother.
 */
final class ChickRow {

    /** From the middle of the mother to the first chick, and between two of them, along the way. */
    static final double FIRST_GAP = 1;

    static final double GAP = 0.62;

    /** So far from the middle of the mother they sleep. */
    static final double BESIDE = 0.95;

    /** To her right (negative: left) from where she looks, the best places first. Behind her is the house. */
    private static final int[] BEDS = {80, -80, 38, -38, 120, -120, 160, -160};

    /** A bed is as high as the mother lies. */
    private static final double FLAT = 0.1;

    /** In one step. Whoever has fallen behind is faster than the mother. */
    private static final double FASTEST = 0.3;

    /** From here on she turns back instead of going around a corner: the cosine of the angle. */
    private static final double BACK = -0.5;

    /** They make room when she is so close in front of them, until she is past. */
    private static final double COMES = 1.3;

    private static final double PAST = -0.6;

    /** So far beside her way there is room. */
    static final double ROOM = 0.7;

    private static final double SIDESTEP = 0.17;

    /** Half of a chick. */
    private static final double HALF = 0.2;

    /** Not down from a jetty or up a wall. */
    private static final double MAX_STEP = 0.55;

    private static final double MOVES = 1e-3;

    /** How high the ground is. */
    interface Ground {

        /** @param near for somebody at this height */
        Optional<Level> at(double x, double near, double z);
    }

    /**
     * @param yaw where it goes or looks
     * @param isMoving whether it has moved in this step
     */
    record Place(Vector position, boolean swims, float yaw, boolean isMoving) {}

    private static final class Chick {

        private final int number;
        private Vector position;
        private Vector bed;
        private boolean swims;
        private float yaw;
        private boolean isMoving;

        /** Until the mother is far enough ahead. */
        private boolean waits = true;

        /** From its place in the row, in the step before. */
        private double away = Double.MAX_VALUE;

        Chick(int number, Vector position, boolean swims, float yaw) {
            this.number = number;
            this.position = position.clone();
            this.bed = this.position;
            this.swims = swims;
            this.yaw = yaw;
        }

        private double behind() {
            return FIRST_GAP + this.number * GAP;
        }

        private void waitForRow() {
            this.waits = true;
            this.away = Double.MAX_VALUE;
        }

        private void goTowards(Vector goal) {
            Vector way = goal.clone().subtract(this.position);
            double length = way.length();
            if (length > FASTEST) way.multiply(FASTEST / length);
            goBy(way);
        }

        private void goBy(Vector way) {
            this.position = this.position.clone().add(way);
            if (Math.hypot(way.getX(), way.getZ()) <= MOVES) return;
            this.isMoving = true;
            this.yaw = (float) Math.toDegrees(Math.atan2(-way.getX(), way.getZ()));
        }

        private Place place() {
            return new Place(this.position.clone(), this.swims, this.yaw, this.isMoving);
        }
    }

    private final Ground ground;
    private final List<Chick> chicks;
    private final Trail trail;

    /** Where the mother went in the last step in which she moved, one block long and flat. */
    private Vector heading = new Vector();

    private boolean isGathered;

    /** They begin around their mother. */
    ChickRow(int count, Vector mother, boolean swims, float yaw, Ground ground) {
        this.ground = ground;
        this.chicks = IntStream.range(0, count)
                .mapToObj(number -> new Chick(number, mother, swims, yaw))
                .toList();
        this.trail = new Trail(FIRST_GAP + count * GAP, mother, swims);
        gather(yaw);
        for (Chick chick : this.chicks) chick.position = chick.bed;
    }

    List<Place> places() {
        return this.chicks.stream().map(Chick::place).toList();
    }

    /** One step, after the mother has made hers. */
    void follow(Vector mother, boolean swims) {
        Vector way = mother.clone().subtract(this.trail.end().place());
        boolean moves = way.length() > MOVES;
        if (moves) lead(mother, swims, way.setY(0));
        for (Chick chick : this.chicks) {
            chick.isMoving = false;
            if (this.isGathered) goToBed(chick);
            else line(chick, moves);
        }
    }

    private void lead(Vector mother, boolean swims, Vector way) {
        boolean isLevel = way.length() > MOVES;
        if (isLevel) way.normalize();
        if (this.isGathered || isLevel && way.dot(this.heading) < BACK) {
            this.isGathered = false;
            Trail.Point here = this.trail.end();
            this.trail.restart(here.place(), here.swims());
            this.chicks.forEach(Chick::waitForRow);
        }
        if (isLevel) this.heading = way;
        this.trail.add(mother, swims);
    }

    // region Row
    private void line(Chick chick, boolean isLed) {
        Optional<Trail.Point> goal = this.trail.at(chick.behind());
        if (chick.waits && !isItsTurn(chick, goal, isLed)) {
            if (isLed) makeRoom(chick);
            return;
        }
        chick.waits = false;
        goal.ifPresent(point -> {
            chick.goTowards(point.place());
            chick.swims = point.swims();
        });
    }

    /** When its place in the row comes past, so it never goes back first. */
    private static boolean isItsTurn(Chick chick, Optional<Trail.Point> goal, boolean isLed) {
        if (goal.isEmpty() || !isLed) return false;
        double away = goal.get().place().distance(chick.position);
        boolean isPast = away >= chick.away;
        chick.away = away;
        return isPast;
    }

    /** Steps off the way of the mother if there is ground. */
    private void makeRoom(Chick chick) {
        Vector from = chick.position.clone().subtract(this.trail.end().place()).setY(0);
        double ahead = from.dot(this.heading);
        Vector side = new Vector(-this.heading.getZ(), 0, this.heading.getX());
        double beside = from.dot(side);
        if (ahead > COMES || ahead < PAST || Math.abs(beside) >= ROOM) return;
        boolean isOnTheWay = Math.abs(beside) < HALF;
        // From the middle of the way one goes to the one side, the next to the other
        boolean toTheSide = isOnTheWay ? chick.number % 2 == 0 : beside > 0;
        if (!step(chick, side, toTheSide ? 1 : -1, beside) && isOnTheWay) step(chick, side, toTheSide ? -1 : 1, beside);
    }

    /** @return false if there is no room */
    private boolean step(Chick chick, Vector side, int sign, double beside) {
        double length = Math.min(SIDESTEP, ROOM - sign * beside);
        Vector way = side.clone().multiply(sign * length);
        Vector edge = chick.position.clone().add(side.clone().multiply(sign * (length + HALF)));
        Vector place = chick.position.clone().add(way);
        Optional<Level> level = level(place);
        if (level.isEmpty() || !isLike(chick, level) || !isLike(chick, level(edge))) return false;
        chick.goBy(way.setY(level.get().height() - chick.position.getY()));
        return true;
    }

    private static boolean isLike(Chick chick, Optional<Level> level) {
        return level.filter(there -> there.isWater() == chick.swims)
                .filter(there -> Math.abs(there.height() - chick.position.getY()) <= MAX_STEP)
                .isPresent();
    }

    private Optional<Level> level(Vector place) {
        return this.ground.at(place.getX(), place.getY(), place.getZ());
    }
    // endregion

    // region Night
    /** From now on they are around her, until she goes on. */
    void gather(float yaw) {
        if (this.isGathered) return;
        this.isGathered = true;
        List<Vector> beds = beds(yaw);
        for (Chick chick : this.chicks) {
            chick.bed = beds.stream()
                    .min(Comparator.comparingDouble(bed -> bed.distanceSquared(chick.position)))
                    .orElse(chick.position);
            beds.remove(chick.bed);
        }
    }

    /** As many as there are chicks, if there is room for all. */
    private List<Vector> beds(float yaw) {
        Vector mother = this.trail.end().place();
        List<Vector> beds = new ArrayList<>();
        for (int turn : BEDS) {
            double angle = Math.toRadians(yaw + turn);
            Vector bed = mother.clone().add(new Vector(-Math.sin(angle) * BESIDE, 0, Math.cos(angle) * BESIDE));
            boolean isFree = level(bed)
                    .filter(level -> !level.isWater() && Math.abs(level.height() - mother.getY()) <= FLAT)
                    .isPresent();
            if (isFree) beds.add(bed);
            if (beds.size() == this.chicks.size()) break;
        }
        return beds;
    }

    private static void goToBed(Chick chick) {
        chick.goTowards(chick.bed);
        if (chick.isMoving) chick.swims = false;
    }
    // endregion
}
