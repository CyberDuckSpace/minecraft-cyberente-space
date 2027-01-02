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
package de.datenente.cyberente.space.moon.station;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/** Where the rooms of a large station are, collected while it is drawn; see {@link StationRooms}. */
final class StationShapes implements Predicate<BlockPos> {

    private final List<Predicate<BlockPos>> shapes = new ArrayList<>();

    void add(Predicate<BlockPos> shape) {
        this.shapes.add(shape);
    }

    void dome(BlockPos middle, int radius) {
        add(pos -> {
            int x = pos.x() - middle.x();
            int z = pos.z() - middle.z();
            return pos.y() >= 0 && x * x + pos.y() * pos.y() + z * z <= radius * radius;
        });
    }

    /** Between two opposite corners, both included, with any coordinates first. */
    void box(BlockPos one, BlockPos other, int roof) {
        Area area = Area.rectangle(one, other);
        add(pos -> pos.y() >= 0 && pos.y() <= roof && area.distance(pos.x(), pos.z()) <= 0);
    }

    @Override
    public boolean test(BlockPos pos) {
        return this.shapes.stream().anyMatch(shape -> shape.test(pos));
    }
}
