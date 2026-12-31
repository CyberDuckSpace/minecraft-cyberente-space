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
package de.datenente.cyberente.space.town.cable;

import de.datenente.cyberente.space.moon.station.BlockPos;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/** The way of the gondola between the stations. Without server, relative to the middle of the town. */
final class CableLine {

    private CableLine() {}

    /** All blocks the cabin and its riders come through. */
    static Stream<BlockPos> cabinWay() {
        double middle = CableStation.MIDDLE + 0.5;
        int floor = CableStation.PLATFORM + 1;
        return blocks(
                        CableStation.WEST.dock() - GondolaModel.HALF_LENGTH,
                        CableStation.EAST.dock() + GondolaModel.HALF_LENGTH)
                .boxed()
                .flatMap(x -> blocks(middle - GondolaModel.HALF_WIDTH, middle + GondolaModel.HALF_WIDTH)
                        .boxed()
                        .flatMap(z -> blocks(floor, floor + GondolaModel.HEIGHT).mapToObj(y -> new BlockPos(x, y, z))));
    }

    private static IntStream blocks(double from, double to) {
        return IntStream.range((int) Math.floor(from), (int) Math.ceil(to));
    }
}
