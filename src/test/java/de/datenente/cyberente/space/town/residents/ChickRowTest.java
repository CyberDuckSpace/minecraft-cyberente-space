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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.datenente.cyberente.space.town.residents.ChickRow.Ground;
import de.datenente.cyberente.space.town.residents.ChickRow.Place;
import de.datenente.cyberente.space.town.residents.Footing.Level;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.Test;

/** A flat place at height 1 with water from x = 20 on. */
class ChickRowTest {

    private static final int COUNT = 4;
    private static final double STEP = DuckWalk.STROLL * DuckWalk.STEP_TICKS;
    private static final double WATER = 0.77;
    private static final Ground FLAT =
            (x, near, z) -> Optional.of(x > 20 ? new Level(WATER, true) : new Level(1, false));

    private final List<Vector> way = new ArrayList<>();
    private Vector mother = new Vector(0.5, 1, 0.5);
    private ChickRow row = row(FLAT);

    private ChickRow row(Ground ground) {
        return new ChickRow(COUNT, this.mother, false, 0, ground);
    }

    /** The mother goes straight to a place, and the chicks never jump. */
    private void walk(double x, double z) {
        Vector goal = new Vector(x, 1, z);
        while (this.mother.clone().setY(1).distance(goal) > 1e-6) {
            Vector left = goal.clone().subtract(this.mother).setY(0);
            this.mother.add(left.multiply(Math.min(1, STEP / left.length())));
            boolean swims = this.mother.getX() > 20;
            this.mother.setY(swims ? WATER : 1);
            this.way.add(this.mother.clone());
            step(swims);
        }
    }

    private void step(boolean swims) {
        List<Place> before = this.row.places();
        this.row.follow(this.mother, swims);
        List<Place> now = this.row.places();
        for (int i = 0; i < COUNT; i++) {
            double way = before.get(i).position().distance(now.get(i).position());
            assertTrue(way < 0.31, "chick " + i + " jumps " + way);
        }
    }

    private void rest(int steps) {
        for (int i = 0; i < steps; i++) step(this.mother.getX() > 20);
    }

    private double offTheWay(Vector place) {
        return this.way.stream()
                .mapToDouble(point -> point.distance(place))
                .min()
                .orElseThrow();
    }

    /** Blocks along the axes, for a way that only has right angles. */
    private static double apart(Vector one, Vector other) {
        return Math.abs(one.getX() - other.getX()) + Math.abs(one.getZ() - other.getZ());
    }

    @Test
    void theyWalkEvenlySpacedBehindHer() {
        walk(12.5, 0.5);
        List<Place> places = this.row.places();
        for (int i = 0; i < COUNT; i++) {
            Vector wanted = new Vector(12.5 - ChickRow.FIRST_GAP - i * ChickRow.GAP, 1, 0.5);
            assertTrue(places.get(i).position().distance(wanted) < 1e-6, i + " at " + places.get(i));
            assertEquals(-90, places.get(i).yaw(), 0.01);
            assertTrue(places.get(i).isMoving());
        }
        rest(1);
        assertTrue(this.row.places().stream().noneMatch(Place::isMoving), "they stop with her");
    }

    @Test
    void theyGoAroundTheCornerWhereSheWent() {
        walk(12.5, 0.5);
        walk(12.5, 2);
        List<Place> places = this.row.places();
        assertEquals(12.5, places.getFirst().position().getX(), 1e-6);
        assertEquals(0.5, places.getLast().position().getZ(), 1e-6);
        double behind = ChickRow.FIRST_GAP;
        for (Place place : places) {
            assertTrue(offTheWay(place.position()) < STEP, "off the way: " + place);
            assertEquals(behind, apart(this.mother, place.position()), 0.05);
            behind += ChickRow.GAP;
        }
    }

    @Test
    void theyGoIntoTheWaterAndOutOfItWhereSheDid() {
        walk(20.5 + ChickRow.FIRST_GAP, 0.5);
        List<Place> places = this.row.places();
        assertTrue(places.getFirst().swims());
        assertEquals(WATER, places.getFirst().position().getY(), 1e-6);
        assertFalse(places.getLast().swims());
        assertEquals(1, places.getLast().position().getY(), 1e-6);
        walk(28, 0.5);
        walk(28, 5);
        walk(18, 5);
        places = this.row.places();
        assertFalse(places.getFirst().swims());
        assertTrue(places.getLast().swims());
    }

    /** Up two stairs: as high as she was at the same place. */
    @Test
    void theyClimbABridgeLikeHer() {
        List<Vector> climb = new ArrayList<>();
        for (int i = 0; i < 60; i++) {
            this.mother.setX(this.mother.getX() + STEP);
            this.mother.setY(1 + 0.3 * Math.clamp(i - 20, 0, 5));
            climb.add(this.mother.clone());
            this.row.follow(this.mother, false);
            if (i < 25) continue;
            for (Place place : this.row.places()) {
                double off = climb.stream()
                        .mapToDouble(point -> point.distance(place.position()))
                        .min()
                        .orElseThrow();
                assertTrue(off < 0.3, "in the air or the ground: " + place);
            }
        }
    }

    /** Out of a dead end: they make room, nobody goes to the end first, and then they are in a row again. */
    @Test
    void whenSheTurnsBackTheyLetHerPass() {
        walk(12.5, 0.5);
        rest(20);
        double first = this.row.places().getFirst().position().getX();
        double closest = Double.MAX_VALUE;
        while (this.mother.getX() > 1) {
            walk(Math.max(0.6, this.mother.getX() - STEP), 0.5);
            for (Place place : this.row.places()) {
                closest = Math.min(closest, place.position().distance(this.mother));
                assertTrue(place.position().getX() <= first + 0.3, "goes to the end: " + place);
            }
        }
        assertTrue(closest > 0.55, "she walks through a chick: " + closest);
        List<Place> places = this.row.places();
        for (int i = 0; i < COUNT; i++) {
            assertEquals(0.5, places.get(i).position().getZ(), 1e-6);
            assertEquals(
                    this.mother.getX() + ChickRow.FIRST_GAP + i * ChickRow.GAP,
                    places.get(i).position().getX(),
                    1e-6);
        }
    }

    /** On a narrow bridge she squeezes past, but nobody steps off it. */
    @Test
    void nobodyMakesRoomWhereThereIsNone() {
        this.row = row((x, near, z) -> Optional.of(new Level(z > 0 && z < 1 ? 1 : -3, false)));
        walk(12.5, 0.5);
        walk(1, 0.5);
        walk(12.5, 0.5);
        for (Place place : this.row.places()) assertEquals(1, place.position().getY(), 1e-6);
    }

    @Test
    void atNightTheyAreAroundHer() {
        walk(12.5, 0.5);
        this.row.gather(90);
        rest(40);
        List<Place> places = this.row.places();
        for (int i = 0; i < COUNT; i++) {
            Vector place = places.get(i).position();
            assertEquals(ChickRow.BESIDE, place.distance(this.mother), 1e-6);
            assertFalse(places.get(i).isMoving());
            for (int other = 0; other < i; other++) {
                assertTrue(place.distance(places.get(other).position()) > 0.5, "one on the other");
            }
        }
        // In the morning they line up again
        walk(2, 0.5);
        for (int i = 0; i < COUNT; i++) {
            Vector wanted = new Vector(2 + ChickRow.FIRST_GAP + i * ChickRow.GAP, 1, 0.5);
            assertTrue(this.row.places().get(i).position().distance(wanted) < 1e-6);
        }
    }

    @Test
    void theyBeginAroundHerWhereThereIsGround() {
        this.row = row((x, near, z) -> Optional.of(new Level(x < 0.5 ? 2 : 1, false)));
        for (Place place : this.row.places()) {
            assertTrue(place.position().getX() >= 0.5, "in a wall: " + place);
        }
        this.row = row((x, near, z) -> Optional.empty());
        for (Place place : this.row.places()) assertEquals(this.mother, place.position());
    }
}
