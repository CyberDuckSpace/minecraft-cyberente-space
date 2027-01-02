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

import de.datenente.cyberente.space.vehicles.horn.HornKind;
import de.datenente.cyberente.space.vehicles.horn.Horns;
import de.datenente.cyberente.space.vehicles.model.CarColors;
import de.datenente.cyberente.space.vehicles.model.CarModel;

/**
 * What makes a car: the same for the item, a placed car and the choice of a player.
 *
 * @param color a key of {@link CarColors#BLOCKS}
 * @param maxKmh its own top speed, or {@link #USUAL_SPEED}
 */
public record CarData(CarModel model, String color, HornKind horn, int maxKmh) {

    /** The usual top speed of the model. */
    public static final int USUAL_SPEED = 0;

    /** Its driver chooses, see {@link Horns}. */
    static final HornKind USUAL_HORN = HornKind.CLASSIC;

    /** With the usual top speed. */
    public CarData(CarModel model, String color, HornKind horn) {
        this(model, color, horn, USUAL_SPEED);
    }

    public CarData withColor(String other) {
        return new CarData(this.model, other, this.horn, this.maxKmh);
    }

    public CarData withHorn(HornKind other) {
        return new CarData(this.model, this.color, other, this.maxKmh);
    }

    public boolean hasOwnHorn() {
        return this.horn != USUAL_HORN;
    }

    public boolean hasOwnSpeed() {
        return this.maxKmh != USUAL_SPEED;
    }
}
