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
package de.datenente.cyberente.space.texts;

import java.util.Arrays;
import java.util.Locale;

/** How large the letters of a floating text are. */
enum TextSize {
    SMALL(0.6F, 0.7F, "floating-text.size.small"),
    MEDIUM(1, 1, "floating-text.size.medium"),
    BIG(2, 1.5F, "floating-text.size.big");

    private final float scale;
    private final float clickWidth;
    private final String nameKey;

    TextSize(float scale, float clickWidth, String nameKey) {
        this.scale = scale;
        this.clickWidth = clickWidth;
        this.nameKey = nameKey;
    }

    /** Medium for one that does not exist: the only one up to Space 3.3. */
    static TextSize of(String id) {
        return Arrays.stream(values())
                .filter(size -> size.id().equals(id))
                .findFirst()
                .orElse(MEDIUM);
    }

    String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    float scale() {
        return this.scale;
    }

    /** In blocks, also the depth: a wider one would stand in the way. */
    float clickWidth() {
        return this.clickWidth;
    }

    String nameKey() {
        return this.nameKey;
    }
}
