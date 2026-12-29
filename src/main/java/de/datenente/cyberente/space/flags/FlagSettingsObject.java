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
package de.datenente.cyberente.space.flags;

import lombok.Getter;
import lombok.Setter;

/** The content of {@code flag-settings.json}, see {@link FlagSettings}. A missing value keeps its default. */
@Getter
@Setter
public class FlagSettingsObject {

    /** At most this many flags per chunk; there is no limit per player. */
    int maxPerChunk = 8;

    /** Designs that need more block displays are skipped when loading. */
    int maxDisplays = 128;

    /** Ticks between two steps of the wave; the client interpolates in between. */
    int updatePeriod = 4;

    /** Largest width and height of a design in pixels. */
    int maxDesignSize = 64;

    /** Largest length of a flag item in blocks. */
    double maxLength = 8.0;

    /** Largest height of a stretched flag item in blocks. */
    double maxHeight = 6.0;

    /** What a flag costs in the flag shop, by its size. */
    int priceSmall = 150;

    int priceMedium = 300;

    int priceLarge = 600;
}
