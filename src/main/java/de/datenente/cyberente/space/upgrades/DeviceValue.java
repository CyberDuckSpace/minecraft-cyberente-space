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

import java.util.List;

/**
 * Something about a {@link Device} that has a level of its own.
 *
 * @param maxLevel the most a file can have; see {@link #USUAL_LEVELS}
 * @param figures all of them get better with the level
 */
public record DeviceValue(ValueKind kind, int maxLevel, List<Figure> figures) {

    /** What most values have; fewer where more would bring nothing. */
    public static final int USUAL_LEVELS = 7;

    public static final int MAX_LEVEL = 10;

    public DeviceValue {
        figures = List.copyOf(figures);
        if (maxLevel < 1 || maxLevel > MAX_LEVEL) throw new IllegalArgumentException("Level " + maxLevel);
    }

    public DeviceValue(ValueKind kind, int maxLevel, Figure... figures) {
        this(kind, maxLevel, List.of(figures));
    }

    public String id() {
        return this.kind.id();
    }
}
