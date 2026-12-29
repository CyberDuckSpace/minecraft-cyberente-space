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
package de.datenente.cyberente.space.missions.site;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.datenente.cyberente.space.missions.Planet;
import de.datenente.cyberente.space.moon.station.BlockPos;
import java.util.HashSet;
import java.util.Set;
import org.bukkit.NamespacedKey;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class SiteTest {

    @ParameterizedTest
    @EnumSource(Site.class)
    void itStandsOnTheGroundAndFitsIntoAChunk(Site site) {
        assertTrue(site.halfLength() <= 3 && site.halfWidth() <= 3);
        assertTrue(site.parts().keySet().stream().anyMatch(part -> part.y() == 0));
        for (BlockPos part : site.parts().keySet()) assertTrue(part.y() >= 0, part.toString());
    }

    /** Then no meteoroid hits it, and it cannot be taken for ground. */
    @ParameterizedTest
    @EnumSource(Site.class)
    void itIsNoGround(Site site) {
        site.parts().values().forEach(part -> assertFalse(Planet.EARTH.isGood(part), part.toString()));
        for (Planet planet : Planet.AIRLESS) {
            site.parts().values().forEach(part -> assertFalse(planet.isNatural(part), part.toString()));
            site.finished().values().forEach(part -> assertFalse(planet.isNatural(part), part.toString()));
        }
    }

    @ParameterizedTest
    @EnumSource(Site.class)
    void finishedItLooksDifferentAtPartsItHas(Site site) {
        site.finished().forEach((place, material) -> {
            assertTrue(site.parts().containsKey(place), place.toString());
            assertFalse(site.parts().get(place) == material, place.toString());
        });
    }

    /** What is worked on has to show when it is done, except for the probe: that one goes at once. */
    @ParameterizedTest
    @EnumSource(Site.class)
    void onlyWorkIsFinished(Site site) {
        assertEquals(site.isForClicks() && site != Site.PROBE, !site.finished().isEmpty());
    }

    @Test
    void eachHasItsOwnKey() {
        Set<NamespacedKey> keys = new HashSet<>();
        for (Site site : Site.values()) assertTrue(keys.add(site.key()), site.toString());
    }
}
