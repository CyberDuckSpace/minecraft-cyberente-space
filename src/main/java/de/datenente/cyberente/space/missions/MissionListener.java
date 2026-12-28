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
package de.datenente.cyberente.space.missions;

import java.util.UUID;

/**
 * Hears about the missions of the players, see {@link Missions#addListener}. Called one after the other on the global
 * region, after it is saved.
 *
 * <p>A mission of a party is told once for each member who is on this server, wherever the step was made. One of their own is
 * told by the server where it happened.
 */
public interface MissionListener {

    default void accepted(UUID player, Mission mission) {}

    /** @param delivered how much of the stage is done now */
    default void progressed(UUID player, Mission mission, int delivered) {}

    /** @param stage the number of the finished one, from 1 */
    default void finished(UUID player, Mission mission, int stage) {}

    default void failed(UUID player, Mission mission, FailReason reason) {}

    /** Given up, or the player has left the party that has it. */
    default void cancelled(UUID player, Mission mission) {}
}
