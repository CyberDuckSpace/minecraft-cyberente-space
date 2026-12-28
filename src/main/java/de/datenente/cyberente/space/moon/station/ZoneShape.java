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
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** What is inside of a building and what is close to it, relative to its middle. */
final class ZoneShape {

    /** Blocks around a building that belong to its zone, also above and below it. */
    static final int MARGIN = 10;

    private static final int[][] STEPS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    private record Column(int x, int z) {}

    private record Span(int min, int max) {

        Span with(int y) {
            return new Span(Math.min(this.min, y), Math.max(this.max, y));
        }
    }

    /** From the lowest to the highest block of the building. */
    private final Map<Column, Span> inside = new HashMap<>();

    private final Set<Column> around = new HashSet<>();
    private Span height = new Span(Integer.MAX_VALUE, Integer.MIN_VALUE);

    ZoneShape(Collection<BlockPos> blocks) {
        for (BlockPos block : blocks) {
            Column column = new Column(block.x(), block.z());
            Span span = this.inside.get(column);
            this.inside.put(column, span == null ? new Span(block.y(), block.y()) : span.with(block.y()));
            this.height = this.height.with(block.y());
        }
        for (Column column : this.inside.keySet()) {
            // What is around the others is around the edge
            if (!isEdge(column)) continue;
            for (int dx = -MARGIN; dx <= MARGIN; dx++) {
                for (int dz = -MARGIN; dz <= MARGIN; dz++) {
                    if (dx * dx + dz * dz <= MARGIN * MARGIN) {
                        this.around.add(new Column(column.x() + dx, column.z() + dz));
                    }
                }
            }
        }
    }

    private boolean isEdge(Column column) {
        return !this.inside.containsKey(new Column(column.x() + 1, column.z()))
                || !this.inside.containsKey(new Column(column.x() - 1, column.z()))
                || !this.inside.containsKey(new Column(column.x(), column.z() + 1))
                || !this.inside.containsKey(new Column(column.x(), column.z() - 1));
    }

    /** The outline of the zone seen from above. */
    List<BorderEdge> border() {
        List<BorderEdge> border = new ArrayList<>();
        for (Column column : this.around) {
            for (int[] step : STEPS) {
                Column next = new Column(column.x() + step[0], column.z() + step[1]);
                if (this.around.contains(next) || this.inside.containsKey(next)) continue;
                border.add(new BorderEdge(column.x(), column.z(), step[0], step[1]));
            }
        }
        return List.copyOf(border);
    }

    /** Between floor and roof. */
    boolean isInside(int x, int y, int z) {
        Span span = this.inside.get(new Column(x, z));
        return span != null && y >= span.min() && y <= span.max();
    }

    /** Next to, above or below the building. */
    boolean isAround(int x, int y, int z) {
        if (y < this.height.min() - MARGIN || y > this.height.max() + MARGIN || isInside(x, y, z)) return false;
        Column column = new Column(x, z);
        return this.around.contains(column) || this.inside.containsKey(column);
    }
}
