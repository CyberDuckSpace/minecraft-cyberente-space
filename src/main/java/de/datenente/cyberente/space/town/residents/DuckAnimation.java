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

/** How a duck moves: which frame of the model is shown when, and how the whole body sways with it. */
final class DuckAnimation {

    /** All frames of the pack: stands, 1 to 4 waddles, 5 and 6 swims, 7 and 8 quacks, 9 sits. */
    static final int FRAMES = 10;

    /** How long one stays, also the time in which the body gets there. */
    static final int FRAME_TICKS = 4;

    private static final int SWIM_TICKS = 8;

    /** Two quacks. */
    static final int QUACK_TICKS = 24;

    private static final int[] QUACK = {7, 8, 7, 0, 7, 8};

    /** Leans over the foot on the ground. */
    private static final float[] LEAN = {5, 0, -5, 0};

    private static final float STEP_LIFT = 0.04f;
    private static final float WAVE = 0.03f;
    private static final float WAVE_TILT = 3;

    private DuckAnimation() {}

    /** What a duck is doing. The resource pack for Bedrock knows them by their number, see {@link BedrockDuck}. */
    enum Activity {
        STAND,
        WALK,
        SWIM,
        QUACK,
        SIT
    }

    /**
     * @param frame of the model
     * @param roll degrees to its right side
     * @param pitch degrees forward
     * @param lift blocks up
     */
    record Pose(int frame, float roll, float pitch, float lift) {}

    /** @param ticks since it began to do this */
    static Pose at(Activity activity, int ticks) {
        return switch (activity) {
            case STAND -> new Pose(0, 0, 0, 0);
            case SIT -> new Pose(9, 0, 0, 0);
            case WALK -> {
                int step = ticks / FRAME_TICKS % LEAN.length;
                yield new Pose(1 + step, LEAN[step], 0, step % 2 == 0 ? 0 : STEP_LIFT);
            }
            case SWIM -> {
                boolean isUp = ticks / SWIM_TICKS % 2 == 0;
                yield new Pose(isUp ? 5 : 6, 0, isUp ? WAVE_TILT : -WAVE_TILT, isUp ? WAVE : 0);
            }
            case QUACK -> {
                int part = ticks / FRAME_TICKS;
                yield new Pose(part < QUACK.length ? QUACK[part] : 0, 0, 0, 0);
            }
        };
    }
}
