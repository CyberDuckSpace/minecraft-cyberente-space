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
package de.datenente.cyberente.space.missions.haul;

import de.datenente.cyberente.space.missions.MissionArea;
import de.datenente.cyberente.space.missions.MissionPlaces;
import de.datenente.cyberente.space.missions.Planet;
import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Predicate;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.jspecify.annotations.Nullable;

/**
 * Where something heavy is fetched or brought, as {@code missions.json} says it: {@code "moon"} or {@code "mars"} for another
 * place each time, {@code "moon 120 -340"} for a fixed one.
 */
record HaulPlace(Planet planet, @Nullable Fixed fixed) {

    /** X and Z. */
    record Fixed(int x, int z) {}

    /** So many places are tried until one lies outside of the protected zones. */
    private static final int ATTEMPTS = 24;

    private static final int WORDS_WHEN_FIXED = 3;

    static HaulPlace parse(String name, @Nullable String text) {
        String[] words = text == null ? new String[0] : text.strip().split("\\s+");
        Planet planet = words.length != 1 && words.length != WORDS_WHEN_FIXED
                ? null
                : Arrays.stream(Planet.values())
                        .filter(known -> known.name().toLowerCase(Locale.ROOT).equals(words[0]))
                        .findFirst()
                        .orElse(null);
        if (planet != null && words.length == 1) return new HaulPlace(planet, null);
        try {
            if (planet != null) {
                return new HaulPlace(planet, new Fixed(Integer.parseInt(words[1]), Integer.parseInt(words[2])));
            }
        } catch (NumberFormatException noNumber) {
            // Told below
        }
        throw new IllegalArgumentException(
                "\"" + name + "\" is neither \"moon\" nor \"mars\", with or without X and Z behind it: " + text);
    }

    /**
     * Without a height. From any thread.
     *
     * @param here this world is taken if it is on the planet
     * @param isProtected nothing heavy gets in there
     */
    Optional<Location> find(
            MissionPlaces places, World here, MissionArea area, String seed, Predicate<Block> isProtected) {
        Location station = places.station(this.planet, here).orElse(null);
        if (station == null) return Optional.empty();
        if (this.fixed != null) {
            return Optional.of(new Location(station.getWorld(), this.fixed.x() + 0.5, 0, this.fixed.z() + 0.5));
        }
        Optional<Location> place = Optional.empty();
        for (int attempt = 0; attempt < ATTEMPTS; attempt++) {
            place = places.find(this.planet, here, area, attempt == 0 ? seed : seed + "#" + attempt);
            boolean isOutside = place.filter(found -> !isProtected.test(atHeight(found, station)))
                    .isPresent();
            if (isOutside) return place;
        }
        return place;
    }

    /** The zones reach far above and below what they protect. */
    private static Block atHeight(Location place, Location station) {
        return place.getWorld().getBlockAt(place.getBlockX(), station.getBlockY(), place.getBlockZ());
    }
}
