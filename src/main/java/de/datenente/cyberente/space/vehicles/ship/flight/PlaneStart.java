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
package de.datenente.cyberente.space.vehicles.ship.flight;

/** How planes start and land, chosen by each pilot in {@code /settings}. The names are saved. */
public enum PlaneStart {
    /** Straight up like the UFO, and it hovers. */
    HOVER("plane.start.hover", "plane.hint.hover"),
    /** With a run-up, see {@link RunUp}. */
    RUN_UP("plane.start.run-up", "plane.hint.run-up");

    private final String nameKey;
    private final String hintKey;

    PlaneStart(String nameKey, String hintKey) {
        this.nameKey = nameKey;
        this.hintKey = hintKey;
    }

    /** What the pilot reads when they get in. */
    public String hintKey() {
        return this.hintKey;
    }

    String nameKey() {
        return this.nameKey;
    }
}
