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

import de.datenente.cyberente.space.race.times.TimedCourse;
import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;

/**
 * The ready-made courses, one for each length. They never change, so times on them can be compared: whoever changes one gives
 * it a new {@link #id}, and its times start again.
 */
public enum Course implements TimedCourse {
    SPRINT("sprint_1", "race.course.sprint", TrackLength.SMALL, TrackVariant.LEVEL, new double[][] {
        {-48, -30, 18}, {34, -30, 18}, {52, 6, 18}, {20, 34, 16}, {-8, 18, 20}, {-46, 32, 16}
    }),
    CANYON("canyon_1", "race.course.canyon", TrackLength.MEDIUM, TrackVariant.HILLS, new double[][] {
        {-86, -54, 22},
        {30, -54, 26},
        {50, -14, 20},
        {90, -20, 17},
        {84, 44, 22},
        {24, 48, 24},
        {-6, 14, 24},
        {-50, 52, 20},
        {-92, 34, 18}
    }),
    CRATER("crater_1", "race.course.crater", TrackLength.LARGE, TrackVariant.LEVEL, new double[][] {
        {-150, -70, 26},
        {-20, -92, 60},
        {80, -60, 30},
        {112, -108, 20},
        {160, -70, 20},
        {150, 30, 40},
        {80, 40, 20},
        {70, 100, 22},
        {0, 104, 24},
        {-20, 34, 24},
        {-80, 26, 24},
        {-100, 88, 24},
        {-160, 60, 24}
    }),
    MARATHON("marathon_1", "race.course.marathon", TrackLength.HUGE, TrackVariant.HILLS, new double[][] {
        {-230, -130, 40},
        {-60, -150, 80},
        {20, -90, 40},
        {90, -160, 36},
        {230, -140, 40},
        {250, -30, 40},
        {150, 0, 30},
        {160, 80, 30},
        {250, 110, 24},
        {210, 180, 24},
        {60, 160, 40},
        {40, 60, 30},
        {-50, 50, 30},
        {-70, 150, 30},
        {-180, 170, 40},
        {-250, 90, 30},
        {-170, 20, 30},
        {-250, -40, 24}
    });

    private final String id;
    private final String messageKey;
    private final TrackLength length;
    private final TrackVariant variant;
    private final double[][] corners;

    Course(String id, String messageKey, TrackLength length, TrackVariant variant, double[][] corners) {
        this.id = id;
        this.messageKey = messageKey;
        this.length = length;
        this.variant = variant;
        this.corners = corners;
    }

    @Override
    public String id() {
        return this.id;
    }

    @Override
    public String messageKey() {
        return this.messageKey;
    }

    public TrackLength length() {
        return this.length;
    }

    public TrackVariant variant() {
        return this.variant;
    }

    public static Course of(TrackLength length) {
        return Arrays.stream(values())
                .filter(course -> course.length == length)
                .findFirst()
                .orElseThrow();
    }

    Centerline line() {
        List<Corner> all = IntStream.range(0, this.corners.length)
                .mapToObj(index -> this.corners[index])
                .map(corner -> new Corner(new Point(corner[0], corner[1]), corner[2]))
                .toList();
        return Centerline.of(all).orElseThrow(() -> new IllegalStateException("The course " + this.id + " is broken"));
    }
}
