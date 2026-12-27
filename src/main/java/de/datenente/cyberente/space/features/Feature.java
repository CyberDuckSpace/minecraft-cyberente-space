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
package de.datenente.cyberente.space.features;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.jspecify.annotations.Nullable;

/** What a server admin can switch on and off, in {@code config.json} or with {@code /space}. */
public enum Feature {
    CAR("feature.car", null),
    UFO("feature.ufo", null),
    MOON("feature.moon", null),
    /** New stations; a finished one stays in the world. */
    STATION("feature.station", MOON),
    COWS("feature.cows", MOON),
    METEOROIDS("feature.meteoroids", MOON),
    LASERS("feature.lasers", MOON),
    /** The leader in the station and the missions; crystals can always be mined. */
    MISSIONS("feature.missions", MOON),
    MARS("feature.mars", null),
    /** Planting chickens on farmland. */
    CHICKEN("feature.chicken", null),
    CHICKEN_REWARD("feature.chicken-reward", CHICKEN),
    /** Worlds with random recipes. */
    RECIPES("feature.recipes", null);

    private final String messageKey;

    /** Without this feature the other one does nothing, whatever its own switch says. */
    private final @Nullable Feature parent;

    Feature(String messageKey, @Nullable Feature parent) {
        this.messageKey = messageKey;
        this.parent = parent;
    }

    /** The name in the file and in commands. */
    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** The text that describes it to players. */
    public String messageKey() {
        return this.messageKey;
    }

    public Optional<Feature> parent() {
        return Optional.ofNullable(this.parent);
    }

    /** The feature with this name, ignoring case. */
    public static Optional<Feature> find(String id) {
        return Arrays.stream(values())
                .filter(feature -> feature.id().equalsIgnoreCase(id))
                .findFirst();
    }

    public static List<String> ids() {
        return Arrays.stream(values()).map(Feature::id).toList();
    }
}
