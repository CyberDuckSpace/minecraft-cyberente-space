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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ConfigLayoutTest {

    @Test
    void everyFeatureHasExactlyOnePlace() {
        Map<Feature, ConfigLayout.Place> places = ConfigLayout.places();
        assertEquals(EnumSet.allOf(Feature.class), EnumSet.copyOf(places.keySet()), "features without a place");
        Set<String> paths = new HashSet<>();
        for (ConfigLayout.Place place : places.values()) {
            assertTrue(paths.add(place.path()), place.path() + " is taken twice");
        }
    }

    @Test
    void keysAreCamelCaseAndOnlyMainSwitchesAreCalledEnabled() {
        for (Map.Entry<Feature, ConfigLayout.Place> entry :
                ConfigLayout.places().entrySet()) {
            String key = entry.getValue().key();
            assertTrue(key.matches("[a-z][a-zA-Z]*"), key);
            if (key.equals(ConfigLayout.ENABLED)) {
                boolean mainSwitch = ConfigLayout.places().entrySet().stream()
                        .filter(other -> other.getValue()
                                .section()
                                .equals(entry.getValue().section()))
                        .filter(other -> other.getKey() != entry.getKey())
                        .allMatch(other -> dependsOn(other.getKey(), entry.getKey()));
                assertTrue(mainSwitch, entry.getValue().path());
            }
        }
    }

    private static boolean dependsOn(Feature feature, Feature main) {
        return feature.parent()
                .map(parent -> parent == main || dependsOn(parent, main))
                .orElse(false);
    }

    @Test
    void theSectionsAreInTheOrderOfTheFile() {
        List<String> sections = ConfigLayout.places().values().stream()
                .map(ConfigLayout.Place::section)
                .distinct()
                .toList();
        assertEquals(
                List.of(
                        "",
                        "worlds",
                        "stations",
                        "outerRing",
                        "vacuum",
                        "defense",
                        "life",
                        "vehicles",
                        "gear",
                        "trade",
                        "flags",
                        "storage",
                        "creative"),
                sections);
    }

    @Test
    void idsAreCamelCase() {
        assertEquals("armoredCar", Feature.ARMORED_CAR.id());
        assertEquals("vehicle", Feature.VEHICLE.id());
        assertEquals("verdaniaAnimals", Feature.VERDANIA_ANIMALS.id());
    }
}
