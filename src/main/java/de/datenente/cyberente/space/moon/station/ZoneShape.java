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
import java.util.Arrays;
import java.util.BitSet;
import java.util.Collection;
import java.util.HashSet;
import java.util.IntSummaryStatistics;
import java.util.List;
import java.util.Set;

/** A building and what is close to it, relative to its middle. */
final class ZoneShape {

    /** Blocks around a building that belong to its zone, also above and below it. */
    static final int MARGIN = 30;

    private static final int[][] STEPS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    private record Column(int x, int z) {

        Column next(int[] step) {
            return new Column(this.x + step[0], this.z + step[1]);
        }
    }

    private final Set<Column> columns = new HashSet<>();
    private final int bottom;
    private final int top;

    /** The outer columns to each side: most questions are about places far away. */
    private int west;

    private int east;
    private int north;
    private int south;

    ZoneShape(Collection<BlockPos> blocks) {
        this(blocks, MARGIN);
    }

    /** @param margin blocks around them, also above and below */
    ZoneShape(Collection<BlockPos> blocks, int margin) {
        for (BlockPos block : blocks) this.columns.add(new Column(block.x(), block.z()));
        IntSummaryStatistics height = blocks.stream().mapToInt(BlockPos::y).summaryStatistics();
        this.bottom = height.getMin() - margin;
        this.top = height.getMax() + margin;
        addMargin(margin);
    }

    /** A box without a margin, from 0 to this corner. */
    ZoneShape(BlockPos corner) {
        for (int x = 0; x <= corner.x(); x++) {
            for (int z = 0; z <= corner.z(); z++) this.columns.add(new Column(x, z));
        }
        this.bottom = 0;
        this.top = corner.y();
        this.east = corner.x();
        this.south = corner.z();
    }

    private void addMargin(int margin) {
        // What is close to the others is close to the edge
        List<Column> edge = this.columns.stream()
                .filter(column -> Arrays.stream(STEPS).anyMatch(step -> !this.columns.contains(column.next(step))))
                .toList();
        IntSummaryStatistics wide = edge.stream().mapToInt(Column::x).summaryStatistics();
        IntSummaryStatistics deep = edge.stream().mapToInt(Column::z).summaryStatistics();
        this.west = wide.getMin() - margin;
        this.east = wide.getMax() + margin;
        this.north = deep.getMin() - margin;
        this.south = deep.getMax() + margin;
        // A disc around each of them, row by row: a town has far too many columns to compare them with each other
        BitSet[] rows = new BitSet[this.south - this.north + 1];
        Arrays.setAll(rows, row -> new BitSet());
        for (int dz = -margin; dz <= margin; dz++) {
            int reach = (int) Math.sqrt((double) margin * margin - dz * dz);
            for (Column column : edge) {
                int middle = column.x() - this.west;
                rows[column.z() + dz - this.north].set(middle - reach, middle + reach + 1);
            }
        }
        for (int row = 0; row < rows.length; row++) {
            int z = this.north + row;
            rows[row].stream().forEach(x -> this.columns.add(new Column(this.west + x, z)));
        }
    }

    /** The outline of the zone seen from above. */
    List<BorderEdge> border() {
        List<BorderEdge> border = new ArrayList<>();
        for (Column column : this.columns) {
            for (int[] step : STEPS) {
                if (this.columns.contains(column.next(step))) continue;
                border.add(new BorderEdge(column.x(), column.z(), step[0], step[1]));
            }
        }
        return List.copyOf(border);
    }

    /** In the building, next to it, above or below. */
    boolean contains(int x, int y, int z) {
        return y >= this.bottom && y <= this.top && isNear(x, z, 0) && this.columns.contains(new Column(x, z));
    }

    /** Whether one of these heights belongs to it. */
    boolean hasHeight(int low, int high) {
        return low <= this.top && high >= this.bottom;
    }

    /** Whether it has a column in this rectangle, both corners included. */
    boolean hasColumn(int fromX, int fromZ, int toX, int toZ) {
        for (int x = Math.max(fromX, this.west); x <= Math.min(toX, this.east); x++) {
            for (int z = Math.max(fromZ, this.north); z <= Math.min(toZ, this.south); z++) {
                if (this.columns.contains(new Column(x, z))) return true;
            }
        }
        return false;
    }

    /** Whether a column of the zone can be this close. */
    boolean isNear(double x, double z, int range) {
        return x >= this.west - range
                && x <= this.east + 1 + range
                && z >= this.north - range
                && z <= this.south + 1 + range;
    }
}
