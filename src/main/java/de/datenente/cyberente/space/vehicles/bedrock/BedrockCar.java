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
package de.datenente.cyberente.space.vehicles.bedrock;

import de.datenente.cyberente.space.vehicles.model.CarColors;
import de.datenente.cyberente.updater.Version;
import java.util.Optional;

/**
 * What the model of a car on Bedrock has to know. The names are also in the Geyser extension ({@code src/geyser}) and in
 * the resource pack ({@code scripts/server_car.py} of the Bedrock add-on).
 *
 * @param color index in {@link CarColors#NAMES}
 * @param signal a sum of {@link BedrockSignal#DRIVEN} and the others
 * @param speed half blocks per second, above 0 = forward
 * @param bite whether the mouth moves
 */
public record BedrockCar(int color, int signal, int speed, boolean bite) {

    static final String NAMESPACE = "cyberente_server";
    static final String ID = NAMESPACE + ":battle";

    /** The first resource pack with this car; with an older one or none it would be invisible. */
    static final Version FIRST_PACK = Version.of(4, 2, 0);

    static final String COLOR = NAMESPACE + ":color";
    static final String SPEED = NAMESPACE + ":speed";
    static final String DRIVEN = NAMESPACE + ":driven";
    static final String DARK = NAMESPACE + ":dark";
    static final String BRAKING = NAMESPACE + ":braking";
    static final String BITE = NAMESPACE + ":bite";

    static final int MAX_SPEED = 100;

    private static final int TICKS_PER_SECOND = 20;
    private static final int STEPS_PER_BLOCK = 2;

    /** @param pack what the player has got from Geyser, empty for none */
    public static boolean isIn(Optional<Version> pack) {
        return pack.filter(version -> !FIRST_PACK.isNewerThan(version)).isPresent();
    }

    /** A new car, standing. */
    static BedrockCar of(String color) {
        return new BedrockCar(index(color), BedrockSignal.NOBODY, 0, false);
    }

    private static int index(String color) {
        return Math.max(0, CarColors.NAMES.indexOf(color));
    }

    BedrockCar withColor(String newColor) {
        return new BedrockCar(index(newColor), this.signal, this.speed, this.bite);
    }

    BedrockCar withSignal(int newSignal) {
        return new BedrockCar(this.color, newSignal, this.speed, this.bite);
    }

    /** Coarse steps: a new speed costs a packet for each player around. */
    BedrockCar moving(double blocksPerTick, boolean biting) {
        long steps = Math.round(blocksPerTick * TICKS_PER_SECOND * STEPS_PER_BLOCK);
        return new BedrockCar(this.color, this.signal, Math.clamp(steps, -MAX_SPEED, MAX_SPEED), biting);
    }

    boolean has(int state) {
        return (this.signal & state) != 0;
    }
}
