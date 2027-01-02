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
package de.datenente.cyberente.space.vehicles.controls;

/**
 * Tells clicks apart: a held right button clicks again and again, about every four ticks, and the server does not hear
 * when it is let go. In ticks of anything that counts them, for example of the vehicle.
 */
public final class HeldButton {

    /** Only a click after a pause of this many ticks is a new one; without a click for so long the button is up. */
    static final int PAUSE = 8;

    /** One click can arrive several times (both hands, block and air); only after this many ticks it is a repeated one. */
    static final int REPEAT = 3;

    private int first = -PAUSE;
    private int last = -PAUSE;

    /** The last press has not been reported by {@link #wasTapped} yet. */
    private boolean open;

    /** @return whether this click is a new one */
    public boolean press(int tick) {
        boolean fresh = !isRecent(tick);
        if (fresh) {
            this.first = tick;
            this.open = true;
        }
        this.last = tick;
        return fresh;
    }

    private boolean isRecent(int tick) {
        return tick - this.last < PAUSE;
    }

    private boolean isRepeated() {
        return this.last - this.first >= REPEAT;
    }

    /** Whether the button is down for longer than a tap. */
    public boolean isHeld(int tick) {
        return isRepeated() && isRecent(tick);
    }

    /** True once after a short press, as soon as it is clear that it was one. */
    public boolean wasTapped(int tick) {
        if (!this.open || isRecent(tick)) return false;
        this.open = false;
        return !isRepeated();
    }

    /** Forgets the press that is going on. */
    public void reset() {
        this.open = false;
        this.first = this.last;
    }
}
