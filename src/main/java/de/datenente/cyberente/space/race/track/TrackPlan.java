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
package de.datenente.cyberente.space.race.track;

import java.util.Optional;
import java.util.random.RandomGenerator;

/**
 * What somebody chose for a course.
 *
 * @param isOwn with random bends instead of the ready-made course of this length
 * @param variant only counts for an own course, a {@link Course} has its own
 * @param seed for the bends of an own course
 */
public record TrackPlan(TrackLength length, TrackTheme theme, boolean isOwn, TrackVariant variant, long seed) {

    public static final TrackPlan USUAL =
            new TrackPlan(TrackLength.SMALL, TrackTheme.CITY, false, TrackVariant.LEVEL, 0);

    /** Empty for an own course. */
    public Optional<Course> course() {
        return this.isOwn ? Optional.empty() : Optional.of(Course.of(this.length));
    }

    TrackVariant usedVariant() {
        return course().map(Course::variant).orElse(this.variant);
    }

    Centerline line() {
        return course().map(Course::line).orElseGet(() -> OwnCourse.create(this.length, this.seed));
    }

    public TrackPlan with(TrackLength other) {
        return new TrackPlan(other, this.theme, this.isOwn, this.variant, this.seed);
    }

    public TrackPlan with(TrackTheme other) {
        return new TrackPlan(this.length, other, this.isOwn, this.variant, this.seed);
    }

    public TrackPlan with(TrackVariant other) {
        return new TrackPlan(this.length, this.theme, this.isOwn, other, this.seed);
    }

    public TrackPlan withOwn(boolean own) {
        return new TrackPlan(this.length, this.theme, own, this.variant, this.seed);
    }

    /** Other bends than all before. */
    public TrackPlan shuffled(RandomGenerator random) {
        return new TrackPlan(this.length, this.theme, this.isOwn, this.variant, random.nextLong());
    }
}
