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
package de.datenente.cyberente.space.vehicles;

import io.papermc.paper.math.Rotations;
import org.bukkit.entity.ArmorStand;

/**
 * Tells the model that Bedrock players see what it cannot know: whether somebody drives, brakes or how dark it is.
 *
 * <p>The model is worn by an invisible armor stand and can only ask that one. So the state is the angle of its left leg:
 * nobody sees it, Geyser hands it on as the skin ID, and the resource pack reads it there ({@code state_variables} in
 * {@code scripts/bedrock_lights.py}). Packs that do not know it ignore it. Java players never get the armor stand.
 *
 * <p>Only a new state costs a packet. On the region of the vehicle.
 */
final class BedrockSignal {

    static final int NOBODY = 0;

    // A state is a sum of these; the resource pack has the same numbers
    static final int DRIVEN = 1;
    static final int DARK = 2;
    static final int BRAKING = 4;

    /** Degrees between two states. */
    static final int STEP = 10;

    private final ArmorStand bedrockBody;
    private int shown = NOBODY;

    BedrockSignal(ArmorStand bedrockBody) {
        this.bedrockBody = bedrockBody;
    }

    void show(int state) {
        if (state == this.shown) return;
        this.shown = state;
        this.bedrockBody.setLeftLegRotations(Rotations.ofDegrees(0, 0, degrees(state)));
    }

    /** In the middle of the step, so it does not matter how Geyser rounds. */
    static double degrees(int state) {
        return state == NOBODY ? 0 : state * STEP + STEP / 2.0;
    }
}
