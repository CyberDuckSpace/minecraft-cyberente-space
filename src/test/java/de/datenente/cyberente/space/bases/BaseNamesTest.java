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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.datenente.cyberente.space.missions.Planet;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class BaseNamesTest {

    @Test
    void everyBaseHasItsOwnNameAndWarp() {
        Set<String> ids = new HashSet<>();
        for (Planet planet : Planet.values()) {
            Set<String> used = new HashSet<>();
            for (int count = 0; count < 100; count++) {
                String name = BaseNames.next(planet, used);
                assertTrue(used.add(name));
                String id = BaseNames.id(name);
                assertTrue(ids.add(id), id);
                assertTrue(("base_" + id).matches("[a-z0-9_]{1,32}"), id);
                assertEquals(name, BaseNames.name(id));
            }
        }
        assertFalse(ids.contains(""));
    }

    @Test
    void theOrderStaysTheSame() {
        assertEquals("Aurora", BaseNames.next(Planet.MOON, Set.of()));
        assertEquals("Selene", BaseNames.next(Planet.MOON, Set.of("Aurora")));
        assertEquals("Olympus", BaseNames.next(Planet.MARS, Set.of("Aurora")));
    }
}
