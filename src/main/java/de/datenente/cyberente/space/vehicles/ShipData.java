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
package de.datenente.cyberente.space.vehicles;

import org.jspecify.annotations.Nullable;

/**
 * What a spaceship is, apart from what it carries; saved in its item and in its root ({@link ShipTag}).
 *
 * @param color one of {@link CarColors#NAMES}; null only for a UFO nobody has painted
 * @param beam the level of its tractor beam, see {@link BeamPower}; 0 as it was built
 */
record ShipData(ShipKind kind, @Nullable String color, int beam) {

    ShipData(ShipKind kind, @Nullable String color) {
        this(kind, color, 0);
    }

    static ShipData of(ShipKind kind) {
        return new ShipData(kind, kind.defaultColor());
    }

    ShipData withColor(String newColor) {
        return new ShipData(this.kind, newColor, this.beam);
    }

    ShipData withBeam(int level) {
        return new ShipData(this.kind, this.color, level);
    }

    /** The name of the look in the resource pack: the item model in the world, the custom model data in the inventory. */
    String itemModel() {
        String name = "cyberente:" + this.kind.id();
        return this.color == null ? name : name + "_" + this.color;
    }
}
