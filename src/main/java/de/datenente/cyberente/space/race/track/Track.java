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
package de.datenente.cyberente.space.race.track;

import de.datenente.cyberente.space.moon.station.BlockPos;
import java.util.List;
import java.util.Map;

/**
 * A finished course, relative to its middle; the lowest road has its blocks at y = 0.
 *
 * @param line the middle of the road
 * @param halfWidth from there to the edge of the road
 * @param blocks block data strings, without air
 * @param gates in the order they are passed, the first one is start and finish
 * @param grid where the cars start, the best place first
 * @param isOpen there is no road, only gates: everybody goes their own way from one to the next, and the clock of the first lap
 *     starts at the line
 */
public record Track(
        Centerline line,
        double halfWidth,
        Map<BlockPos, String> blocks,
        List<Gate> gates,
        List<Spot> grid,
        boolean isOpen) {

    Track(Centerline line, double halfWidth, Map<BlockPos, String> blocks, List<Gate> gates, List<Spot> grid) {
        this(line, halfWidth, blocks, gates, grid, false);
    }

    /** A course without a road, from gate to gate and back to the first one. */
    public static Track open(List<Gate> gates, List<Spot> grid) {
        List<Point> middles = gates.stream().map(gate -> gate.spot().at()).toList();
        double halfWidth = gates.stream().mapToDouble(Gate::halfWidth).max().orElseThrow();
        // Where a gate is on the line does not matter without a road
        return new Track(Centerline.through(middles), halfWidth, Map.of(), List.copyOf(gates), grid, true);
    }

    /** Further away from the middle of the road nobody is on it any more. */
    public double edge() {
        return this.halfWidth + TrackBlueprint.KERB_WIDTH;
    }
}
