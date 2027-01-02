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
package de.datenente.cyberente.space.upgrades;

/**
 * How well a quackophone quacks: deeper, louder and more often.
 *
 * @param pauseSeconds between two quacks of the same player
 * @param volume how far it can be heard, one is sixteen blocks
 * @param pitch one is as usual, less is deeper
 */
public record QuackPower(int pauseSeconds, double volume, double pitch) {

    private static final Figure PAUSE = Figure.whole("pauseSeconds", 8, 1);
    private static final Figure VOLUME = Figure.decimal("volume", 1.4, 4);
    private static final Figure PITCH = Figure.decimal("pitch", 1, 0.5);

    public static final Device DEVICE = new Device(
            "quackophone",
            "town.invention.quackophone.name",
            new DeviceValue(ValueKind.QUACK, 3, PAUSE, VOLUME, PITCH));

    public static QuackPower of(Strength strength) {
        return new QuackPower(strength.whole(PAUSE), strength.number(VOLUME), strength.number(PITCH));
    }
}
