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
package de.datenente.cyberente.space.vehicles.owners;

import java.time.Duration;
import java.util.OptionalLong;

/**
 * When a vehicle is free for everybody. All times are those of the clock: they go on while the chunk is not loaded and while the
 * server is down.
 *
 * @param unused so long the owner has not sat in it
 * @param away so long the owner has left the server; they can come back until then
 * @param startedAt when the server started (ms)
 */
public record OwnerRules(Duration unused, Duration away, long startedAt) {

    /**
     * @param usedAt when the owner last sat in it, or placed it (ms)
     * @param leftAt when the owner left the server (ms), empty as long as they are on it
     * @return from when on it is free (ms)
     */
    long freeAt(long usedAt, OptionalLong leftAt) {
        long unusedAt = usedAt + this.unused.toMillis();
        if (leftAt.isEmpty()) return unusedAt;
        return Math.min(unusedAt, awaySince(leftAt.getAsLong()) + this.away.toMillis());
    }

    /** Whoever a restart has thrown out can only come back when the server is there again. */
    private long awaySince(long leftAt) {
        boolean isByRestart = leftAt < this.startedAt && leftAt + this.away.toMillis() >= this.startedAt;
        return isByRestart ? this.startedAt : leftAt;
    }
}
