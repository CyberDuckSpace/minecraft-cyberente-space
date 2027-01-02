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
package de.datenente.cyberente.space.race.run;

import org.jspecify.annotations.Nullable;

/** Why somebody drives no longer without having arrived. */
enum Exit {
    LEFT("race.out.left"),
    /** Dead, in a vehicle, in mid-air, or the teleport failed. */
    NOT_READY("race.out.not-ready"),
    NO_VEHICLE("race.out.no-vehicle"),
    /** No gate for too long. */
    IDLE("race.out.idle"),
    /** The others have arrived long ago. */
    LATE("race.out.late"),
    DIED("race.out.left"),
    QUIT(null),
    /** Everybody gets to know why. */
    CANCELLED(null);

    private final @Nullable String messageKey;

    Exit(@Nullable String messageKey) {
        this.messageKey = messageKey;
    }

    @Nullable String messageKey() {
        return this.messageKey;
    }
}
