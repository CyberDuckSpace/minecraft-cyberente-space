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

import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** The air of blueprints from other packages. */
public final class RoomCheck {

    private RoomCheck() {}

    /** The air of a tight room; empty if it has a hole. */
    public static Optional<Set<BlockPos>> air(Map<BlockPos, String> blocks, BlockPos inside) {
        AirScan.Found found = AirScan.from(inside, new AirScanTest.Site(blocks));
        return found.result() == AirScan.Result.TIGHT ? Optional.of(found.inside()) : Optional.empty();
    }

    /** Whether a tight room is connected to a working generator. */
    public static boolean isSupplied(Map<BlockPos, String> blocks, BlockPos inside) {
        return AirSupplyTest.supply(new AirScanTest.Site(blocks), inside).result() == AirSupply.Result.FOUND;
    }
}
