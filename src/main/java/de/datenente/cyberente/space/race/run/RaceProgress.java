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

import de.datenente.cyberente.space.race.track.Centerline;
import de.datenente.cyberente.space.race.track.Gate;
import de.datenente.cyberente.space.race.track.Gate.Crossing;
import de.datenente.cyberente.space.race.track.Point;
import de.datenente.cyberente.space.race.track.Spot;
import de.datenente.cyberente.space.race.track.Track;
import java.util.List;

/**
 * How far somebody is in a race. Only the next gate counts, and only forwards: who takes a short cut or drives backwards gets
 * nowhere. Time is counted in ticks, so everybody has the same time even if the server is slow; where within a tick a gate was
 * passed is known from the way.
 */
public final class RaceProgress {

    /** What happened on the way of the last tick. */
    public enum Step {
        NOTHING,
        GATE,
        LAP,
        FINISH
    }

    /** Slower than this backwards does not count (blocks a tick). */
    private static final double BACKWARDS = -0.15;

    /** So long somebody has to drive backwards before they are told (ticks). */
    private static final int WRONG_WAY_TICKS = 15;

    /** The next gate is still to come. */
    private static final double ALMOST = 0.99;

    private final Track track;
    private final int laps;
    private final Spot start;

    /** Every gate counts again in each lap; the first one is the start line. */
    private int passed;

    private Point last;
    private double place;
    private double ticks;
    private double lapStart;
    private double lastLap;
    private double bestLap = Double.MAX_VALUE;
    private double lastGate;
    private int backwards;

    /** @param start where the car stands before the start */
    public RaceProgress(Track track, int laps, Spot start) {
        this.track = track;
        this.laps = laps;
        this.start = start;
        this.last = start.at();
        this.place = track.line().nearest(start.at(), track.line().length() - 1);
    }

    /** One tick has passed; {@code now} is where they are. Not after the finish. */
    public Step move(Point now) {
        Gate gate = gates().get(next());
        Crossing crossing = gate.crossing(this.last, now);
        watchDirection(now);
        this.last = now;
        double before = this.ticks;
        this.ticks++;
        if (crossing == null || !crossing.isForward()) return Step.NOTHING;
        this.passed++;
        this.lastGate = before + crossing.fraction();
        if (this.passed == 1 && this.track.isOpen()) this.lapStart = this.lastGate;
        if (this.passed == 1 || next() != 1) return Step.GATE;
        this.lastLap = this.lastGate - this.lapStart;
        this.bestLap = Math.min(this.bestLap, this.lastLap);
        this.lapStart = this.lastGate;
        if (this.passed <= this.laps * gates().size()) return Step.LAP;
        this.ticks = this.lastGate;
        return Step.FINISH;
    }

    /** One tick has passed while they were not in their car. */
    public void stand() {
        this.ticks++;
    }

    private void watchDirection(Point now) {
        if (this.track.isOpen()) return;
        Centerline line = this.track.line();
        this.place = line.nearest(now, this.place);
        double heading = line.headingAt(this.place);
        double forward = (now.x() - this.last.x()) * Math.cos(heading) + (now.z() - this.last.z()) * Math.sin(heading);
        this.backwards = forward < BACKWARDS ? this.backwards + 1 : 0;
    }

    /** They were put somewhere: the way there does not count. */
    void put(Spot spot) {
        this.last = spot.at();
        this.place = this.track.line().nearest(spot.at(), spotPlace());
        this.backwards = 0;
    }

    // region State
    private List<Gate> gates() {
        return this.track.gates();
    }

    private int next() {
        return this.passed % gates().size();
    }

    private double spotPlace() {
        return this.passed == 0
                ? this.track.line().length() - 1
                : gates().get((this.passed - 1) % gates().size()).place();
    }

    /** Where to go on after a fall: at the last gate, or at the start. */
    Spot spot() {
        return this.passed == 0
                ? this.start
                : gates().get((this.passed - 1) % gates().size()).spot();
    }

    boolean isWrongWay() {
        return this.backwards >= WRONG_WAY_TICKS;
    }

    public double ticks() {
        return this.ticks;
    }

    /** Since the last gate. */
    double idleTicks() {
        return this.ticks - this.lastGate;
    }

    /** The one that has just ended (ticks). */
    double lastLap() {
        return this.lastLap;
    }

    /** The fastest lap (ticks); only after the first one. */
    public double bestLap() {
        return this.bestLap;
    }

    /** From 1. */
    public int lap() {
        return Math.clamp((this.passed - 1) / gates().size() + 1, 1, this.laps);
    }

    /** To compare with others: gates that were passed, and how far it is to the next one. */
    double score() {
        if (this.track.isOpen()) return this.passed + Math.clamp(1 - toNextGate() / wayToNextGate(), 0, ALMOST);
        double length = this.track.line().length();
        double between = length / gates().size();
        double beyond = this.passed == 0 ? 0 : (this.place - spotPlace() + length) % length;
        // Just before the gate again
        if (beyond > length / 2) beyond = 0;
        return this.passed + Math.min(beyond / between, ALMOST);
    }

    /** In a straight line. */
    private double toNextGate() {
        return nextGate().spot().at().distance(this.last);
    }

    private double wayToNextGate() {
        Point from = this.passed == 0
                ? this.start.at()
                : gates().get(Math.floorMod(next() - 1, gates().size())).spot().at();
        return Math.max(1, from.distance(nextGate().spot().at()));
    }

    public Gate nextGate() {
        return gates().get(next());
    }

    /** How many of this lap they have passed, with the start line; 0 before it. */
    public int passedInLap() {
        return this.passed == 0 ? 0 : (this.passed - 1) % gates().size() + 1;
    }

    public int gatesInLap() {
        return gates().size();
    }

    /** Since the start of the lap they are in, 0 before the line (ticks). */
    public double lapTicks() {
        return this.passed == 0 ? 0 : this.ticks - this.lapStart;
    }

    /** From 0 to 1. */
    public float share() {
        return (float) Math.clamp((score() - 1) / (this.laps * gates().size()), 0, 1);
    }
    // endregion
}
