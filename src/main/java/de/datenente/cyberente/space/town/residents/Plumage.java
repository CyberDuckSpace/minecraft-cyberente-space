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
package de.datenente.cyberente.space.town.residents;

import java.util.List;
import org.bukkit.Color;

/** Colors of the feathers, as in {@code scripts/duck_design.py} of the resource pack. */
public enum Plumage {
    SLATE(0x87B3E0, 0xE8F4FF),
    RUST(0xDD7A49, 0xFFDFBB),
    BROWN(0xB38E6E, 0xFFEACA),
    CREAM(0xFFE2A7, 0xFFF3D5),
    OLIVE(0xABAE68, 0xFFFBDD),
    LILAC(0xBCAEDD, 0xF6EFFF);

    private final int feathers;
    private final int belly;

    Plumage(int feathers, int belly) {
        this.feathers = feathers;
        this.belly = belly;
    }

    List<Color> colors() {
        return List.of(Color.fromRGB(this.feathers), Color.fromRGB(this.belly));
    }
}
