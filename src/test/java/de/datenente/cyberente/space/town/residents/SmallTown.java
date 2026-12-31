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

import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.town.TownLayout;
import de.datenente.cyberente.space.town.TownLayout.Kind;
import de.datenente.cyberente.space.town.TownLayout.Movement;
import de.datenente.cyberente.space.town.TownLayout.Spot;
import de.datenente.cyberente.space.town.TownLayout.Way;
import java.util.List;

/**
 * A square whose short side leads through the water: from {@code a} it is 10 blocks over the pond to {@code jetty}, and 14 around
 * it.
 */
final class SmallTown {

    static final TownLayout LAYOUT = new TownLayout(
            30,
            List.of(
                    spot("a", Kind.CROSSING, 0, 0),
                    spot("b", Kind.CROSSING, 0, 2),
                    spot("c", Kind.CROSSING, 10, 2),
                    spot("jetty", Kind.JETTY, 10, 0),
                    spot("swim", Kind.SWIM, 5, 0),
                    spot("door", Kind.DOOR, -5, 0),
                    spot("home", Kind.HOME, -8, 0),
                    spot("far", Kind.HIDE, 20, 20)),
            List.of(
                    new Way("a", "b", Movement.WALK),
                    new Way("c", "b", Movement.WALK),
                    new Way("c", "jetty", Movement.WALK),
                    new Way("a", "swim", Movement.SWIM),
                    new Way("swim", "jetty", Movement.SWIM),
                    new Way("door", "a", Movement.WALK),
                    new Way("door", "home", Movement.DOOR)));

    private SmallTown() {}

    static Spot spot(String id, Kind kind, int x, int z) {
        return new Spot(id, kind, new BlockPos(x, kind == Kind.SWIM ? 0 : 1, z), 0);
    }
}
