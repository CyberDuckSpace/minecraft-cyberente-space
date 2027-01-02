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
package de.datenente.cyberente.space.missions;

import java.nio.charset.StandardCharsets;
import java.util.SplittableRandom;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * How places of missions lie around a station. The place follows from the seed alone: nothing has to be saved, it is the
 * same after a restart, and each player and stage has its own.
 */
public enum MissionArea {
    /**
     * South-east or south-west, a walk away: animals come in through the open gate of the garage in the south, and the
     * landing pads lie straight in the four directions.
     */
    GARAGE_SIDE(80, 110) {
        @Override
        double degrees(SplittableRandom random) {
            double east = random.nextDouble(35, 55);
            return random.nextBoolean() ? east : 180 - east;
        }
    },
    /** A walk away between the four directions, so never on a landing pad: for camps. */
    OUTSKIRTS(100, 150) {
        @Override
        double degrees(SplittableRandom random) {
            return 90 * random.nextInt(4) + random.nextDouble(25, 65);
        }
    },
    /** All around a side base, seen from its door: outside of the building, on the ground that belongs to it. */
    SIDE_BASE(34, 40) {
        @Override
        double degrees(SplittableRandom random) {
            return random.nextDouble(360);
        }
    },
    /** All around a side base, but outside of what its guards protect: for those who hide there. */
    HIDEOUT(70, 95) {
        @Override
        double degrees(SplittableRandom random) {
            return random.nextDouble(360);
        }
    },

    /** All around, a flight away and behind the landing pads. */
    WILDERNESS(180, 320) {
        @Override
        double degrees(SplittableRandom random) {
            return random.nextDouble(360);
        }
    };

    private final int minDistance;
    private final int maxDistance;

    MissionArea(int minDistance, int maxDistance) {
        this.minDistance = minDistance;
        this.maxDistance = maxDistance;
    }

    /** Blocks from the middle of the station. */
    record Offset(int x, int z) {

        Offset plus(int dx, int dz) {
            return new Offset(this.x + dx, this.z + dz);
        }

        Offset times(double factor) {
            return new Offset((int) Math.round(this.x * factor), (int) Math.round(this.z * factor));
        }

        double distance() {
            return Math.hypot(this.x, this.z);
        }
    }

    /** 0 is east, 90 is south. */
    abstract double degrees(SplittableRandom random);

    /** Nearby. */
    Offset offset(String seed) {
        return offset(seed, null);
    }

    /** @param far in the same directions, but so far away; null for nearby */
    Offset offset(String seed, @Nullable Distance far) {
        long mixed =
                UUID.nameUUIDFromBytes(seed.getBytes(StandardCharsets.UTF_8)).getMostSignificantBits();
        SplittableRandom random = new SplittableRandom(mixed);
        double angle = Math.toRadians(degrees(random));
        double distance = far == null ? random.nextDouble(this.minDistance, this.maxDistance) : far.choose(random);
        return new Offset((int) Math.round(Math.cos(angle) * distance), (int) Math.round(Math.sin(angle) * distance));
    }
}
