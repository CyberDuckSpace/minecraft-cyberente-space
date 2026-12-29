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
package de.datenente.cyberente.space.gravity;

import java.util.UUID;

/** What a {@link GravityLaser} holds. Everything but {@link #isHere} on the region of both. */
public interface Held {

    /**
     * Whether this thread may touch it. If not (Folia: it hangs far away from the holder, and the region has split in between),
     * the laser lets go by itself with its next tick.
     */
    boolean isHere();

    /** The laser lets go. */
    void release(UUID holder);

    /** Further away or closer. */
    void push(UUID holder, double blocks);

    /** The left mouse button: away with it, as far as that is good for it. */
    void fling(UUID holder);

    /** The only button Bedrock players have for the air. */
    void tap(UUID holder, boolean isSneaking);
}
