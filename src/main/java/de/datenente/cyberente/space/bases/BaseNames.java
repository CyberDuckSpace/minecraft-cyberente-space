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
package de.datenente.cyberente.space.bases;

import de.datenente.cyberente.space.missions.Planet;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * Names for side bases, given in this order. Moon and Mars have different ones: warps need a name of their own. The storage
 * of the players belongs to the name, so a world that is made anew has the same bases for them.
 */
final class BaseNames {

    private static final List<String> MOON = List.of(
            "Aurora",
            "Selene",
            "Tycho",
            "Kepler",
            "Artemis",
            "Kopernikus",
            "Apollo",
            "Galilei",
            "Diana",
            "Orbita",
            "Serenitas",
            "Hadley",
            "Lunaris",
            "Gagarin",
            "Perigee",
            "Taurus",
            "Imbrium",
            "Plato",
            "Theia",
            "Zenit");

    private static final List<String> MARS = List.of(
            "Olympus",
            "Phobos",
            "Deimos",
            "Elysium",
            "Tharsis",
            "Hellas",
            "Arcadia",
            "Utopia",
            "Cydonia",
            "Argyre",
            "Amazonis",
            "Nirgal",
            "Gale",
            "Jezero",
            "Noctis",
            "Ophir",
            "Tempe",
            "Syrtis",
            "Vastitas",
            "Chryse");

    private static final char SPACE = '_';

    private BaseNames() {}

    /** The next free one; when all are used they start again with a number. */
    static String next(Planet planet, Set<String> used) {
        List<String> names = of(planet);
        return IntStream.iterate(1, round -> round + 1)
                .boxed()
                .flatMap(round -> names.stream().map(name -> round == 1 ? name : name + " " + round))
                .filter(name -> !used.contains(name))
                .findFirst()
                .orElseThrow();
    }

    /** For warps and the storage. */
    static String id(String name) {
        return name.toLowerCase(Locale.ROOT).replace(' ', SPACE);
    }

    /** The name with this id. */
    static String name(String id) {
        return Arrays.stream(id.split(String.valueOf(SPACE)))
                .filter(word -> !word.isEmpty())
                .map(word -> word.substring(0, 1).toUpperCase(Locale.ROOT) + word.substring(1))
                .collect(Collectors.joining(" "));
    }

    /** The planet that gives this id to a side base; empty if no base is called like that. */
    static Optional<Planet> planetOf(String id) {
        String first = id.replaceFirst("_[1-9][0-9]*$", "");
        return Arrays.stream(Planet.values())
                .filter(planet -> of(planet).stream().map(BaseNames::id).anyMatch(first::equals))
                .findFirst();
    }

    private static List<String> of(Planet planet) {
        return switch (planet) {
            case MOON -> MOON;
            case MARS -> MARS;
            default -> List.of();
        };
    }

    static Stream<String> all() {
        return Stream.concat(MOON.stream(), MARS.stream());
    }
}
