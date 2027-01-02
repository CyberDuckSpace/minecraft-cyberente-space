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
package de.datenente.cyberente.space.vehicles.ship;

import de.datenente.cyberente.space.upgrades.Levels;
import de.datenente.cyberente.space.vehicles.model.CarColors;
import de.datenente.cyberente.space.vehicles.ship.animals.BeamPower;
import org.jspecify.annotations.Nullable;

/**
 * What a spaceship is, apart from what it carries; saved in its item and in its root ({@link ShipTag}).
 *
 * @param color one of {@link CarColors#NAMES}; null only for a UFO nobody has painted
 * @param beam the levels of its tractor beam, see {@link BeamPower}
 */
public record ShipData(ShipKind kind, @Nullable String color, Levels beam) {

    ShipData(ShipKind kind, @Nullable String color) {
        this(kind, color, Levels.NONE);
    }

    static ShipData of(ShipKind kind) {
        return new ShipData(kind, kind.defaultColor());
    }

    ShipData withColor(String newColor) {
        return new ShipData(this.kind, newColor, this.beam);
    }

    ShipData withBeam(Levels levels) {
        return new ShipData(this.kind, this.color, levels);
    }

    /** The name of the look in the resource pack: the item model in the world, the custom model data in the inventory. */
    String itemModel() {
        String name = "cyberente:" + this.kind.id();
        return this.color == null ? name : name + "_" + this.color;
    }
}
