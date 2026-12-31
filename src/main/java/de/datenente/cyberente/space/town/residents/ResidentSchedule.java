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

import de.datenente.cyberente.space.town.TownLayout.Kind;
import de.datenente.cyberente.space.town.residents.DuckAnimation.Activity;
import java.util.Optional;
import java.util.random.RandomGenerator;

/**
 * The day of a duck: by day those without a post go where they like it, at night they sit in front of their house. In times of
 * the world, in which a day has 24000 ticks and begins in the morning.
 */
final class ResidentSchedule {

    private static final int DAY = 24_000;
    private static final int EVENING = 12_500;
    private static final int MORNING = 23_000;

    /** They do not all leave at once. */
    private static final int ONE_AFTER_THE_OTHER = 50;

    /** Until they look at the clock again. */
    private static final int NIGHT_STAY = 200;

    private static final int SECOND = 20;

    /** What they do at a spot. */
    record Stay(Activity activity, int ticks) {}

    private ResidentSchedule() {}

    static boolean isNight(long time, Townsfolk who) {
        long now = Math.floorMod(time, DAY);
        int later = who.ordinal() * ONE_AFTER_THE_OTHER;
        return now >= EVENING + later && now < MORNING + later;
    }

    /** Where to go next; empty for the own post or house. */
    static Optional<Kind> next(Townsfolk who, boolean isNight, RandomGenerator random) {
        if (isNight || who.hasPost()) return Optional.empty();
        Kind kind = who.likes().get(random.nextInt(who.likes().size()));
        return kind == who.base() ? Optional.empty() : Optional.of(kind);
    }

    static Stay stay(Kind where, boolean isNight, RandomGenerator random) {
        if (isNight) return new Stay(Activity.SIT, NIGHT_STAY);
        return switch (where) {
            // In the water they hardly rest
            case SWIM -> new Stay(Activity.STAND, seconds(1, 5, random));
            case JETTY, HARBOUR -> new Stay(sometimes(2, random), seconds(12, 35, random));
            default -> new Stay(sometimes(5, random), seconds(6, 18, random));
        };
    }

    /** Sits once in so many times. */
    private static Activity sometimes(int times, RandomGenerator random) {
        return random.nextInt(times) == 0 ? Activity.SIT : Activity.STAND;
    }

    private static int seconds(int from, int to, RandomGenerator random) {
        return random.nextInt(from * SECOND, to * SECOND);
    }
}
