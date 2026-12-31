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
package de.datenente.cyberente.space.town.missions;

import de.datenente.cyberente.space.town.TownLayout;
import de.datenente.cyberente.space.town.TownPlace;
import de.datenente.cyberente.space.town.Towns;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.SplittableRandom;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.random.RandomGenerator;
import org.bukkit.Location;
import org.bukkit.World;

/** Finds the places of the missions in the town. From any thread. */
final class TownSpots {

    private final Towns towns;
    private final BooleanSupplier enabled;

    TownSpots(Towns towns, BooleanSupplier enabled) {
        this.towns = towns;
        this.enabled = enabled;
    }

    boolean isOn() {
        return this.enabled.getAsBoolean();
    }

    /** The one of this world, else the first there is; empty while it is switched off. */
    Optional<TownPlace> town(World here) {
        return isOn() ? this.towns.in(here).or(this.towns::first) : Optional.empty();
    }

    /** Whether the town has at least so many of these spots. */
    boolean has(TownLayout.Kind kind, int count) {
        return isOn()
                && this.towns
                        .first()
                        .filter(town -> town.layout().spots(kind).size() >= count)
                        .isPresent();
    }

    /** The first one of this kind. */
    Optional<Location> first(TownLayout.Kind kind, World here) {
        return town(here)
                .flatMap(town -> town.layout().spots(kind).stream().findFirst().flatMap(town::at));
    }

    /**
     * One spot after the other in a mixed order, and none twice before all had their turn.
     *
     * @param seed the same one gives the same order
     */
    static Optional<TownLayout.Spot> next(TownPlace town, TownLayout.Kind kind, String seed, int number) {
        List<TownLayout.Spot> spots = new ArrayList<>(town.layout().spots(kind));
        if (spots.isEmpty()) return Optional.empty();
        Collections.shuffle(spots, random(seed));
        return Optional.of(spots.get(number % spots.size()));
    }

    /** Of similar texts, too, the first numbers have nothing to do with each other: a {@link String#hashCode} would not do. */
    static RandomGenerator random(String seed) {
        return new SplittableRandom(
                UUID.nameUUIDFromBytes(seed.getBytes(StandardCharsets.UTF_8)).getMostSignificantBits());
    }
}
