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

import de.datenente.cyberente.space.town.TownLayout;
import de.datenente.cyberente.space.town.TownLayout.Kind;
import de.datenente.cyberente.space.town.TownLayout.Spot;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

/** Which spot belongs to whom: a post, or the front of a house. */
final class Homes {

    /** For a town that has less of something than there are ducks. */
    private static final List<Kind> SPARE = List.of(Kind.DOOR, Kind.CROSSING, Kind.TOUR);

    private Homes() {}

    /** In the order of the layout; who finds no place at all is missing. */
    static Map<Townsfolk, Spot> of(TownLayout layout) {
        Map<Townsfolk, Spot> homes = new EnumMap<>(Townsfolk.class);
        Set<String> taken = new HashSet<>();
        for (Townsfolk who : Townsfolk.values()) {
            Optional<Spot> spot = Stream.concat(Stream.of(who.base()), SPARE.stream())
                    .flatMap(kind -> layout.spots(kind).stream())
                    .filter(free -> !taken.contains(free.id()))
                    .findFirst();
            spot.ifPresent(home -> {
                taken.add(home.id());
                homes.put(who, home);
            });
        }
        return Collections.unmodifiableMap(homes);
    }
}
