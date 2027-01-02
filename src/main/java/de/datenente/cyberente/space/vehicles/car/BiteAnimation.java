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
package de.datenente.cyberente.space.vehicles.car;

import de.datenente.cyberente.space.vehicles.model.BitePose;

/**
 * How the battle car bites: it opens its mouth, shoots it forward, snaps it shut, chews once and pulls it back. The
 * same values as in the addons for Java and Bedrock.
 */
final class BiteAnimation {

    static final int LENGTH_TICKS = 16;

    /** When the mouth snaps shut, that is when mobs get hurt. */
    static final int BITE_TICK = 5;

    /** Pairs of tick and value, straight lines in between. */
    private static final float[][] REACH = {{0, 0}, {3, -0.15f}, {BITE_TICK, 1}, {9, 1}, {LENGTH_TICKS, 0}};

    private static final float[][] OPEN = {{0, 0}, {3, 1}, {4, 1}, {BITE_TICK, 0}, {7, 0.4f}, {8, 0}};

    /** The signal of the ticks before the bite: the mouth opens (up to 0.1) and shoots forward (0.2). */
    private static final float[] OPENING_SIGNALS = {0f, 0.05f, 0.05f, 0.1f, 0.2f};

    /** The mouth is out and half open. */
    private static final float CHEWING_SIGNAL = 0.95f;

    /** Smaller values mean an open mouth; a shut one is almost back there. */
    private static final float MIN_SHUT_SIGNAL = 0.25f;

    private BiteAnimation() {}

    /**
     * The mouth some ticks after the bite began.
     *
     * <p>The resource pack gets one number only, so it has to tell the way out (open) from the way back (shut): up to 0.2
     * the mouth opens and shoots forward, above that it is shut and the number is how far it is out; 0.95 is chewing.
     * The pack has a model for each of them ({@code MOUTH_STAGES} in {@code scripts/generate_car.py}).
     */
    static BitePose at(int ticks) {
        if (ticks <= 0 || ticks >= LENGTH_TICKS) return BitePose.REST;
        float reach = valueAt(REACH, ticks);
        float open = valueAt(OPEN, ticks);
        return new BitePose(reach, open, signal(ticks, reach, open));
    }

    private static float signal(int ticks, float reach, float open) {
        if (ticks < BITE_TICK) return OPENING_SIGNALS[ticks];
        if (open > 0) return CHEWING_SIGNAL;
        return reach < MIN_SHUT_SIGNAL ? 0f : reach;
    }

    private static float valueAt(float[][] frames, float ticks) {
        for (int index = 1; index < frames.length; index++) {
            float[] from = frames[index - 1];
            float[] to = frames[index];
            if (ticks < to[0]) return from[1] + (to[1] - from[1]) * (ticks - from[0]) / (to[0] - from[0]);
        }
        return frames[frames.length - 1][1];
    }
}
