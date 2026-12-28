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
package de.datenente.cyberente.space.missions;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.datenente.cyberente.space.TestMessages;
import java.util.HashSet;
import java.util.Set;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Location;
import org.junit.jupiter.api.Test;

class LeaderTest {

    /** Whoever adds an entry forgets nothing. */
    @Test
    void everybodyHasAPlaceAndANameOfTheirOwn() {
        Set<String> places = new HashSet<>();
        Set<String> names = new HashSet<>();
        for (Leader leader : Leader.values()) {
            assertTrue(places.add(leader.home() + " " + leader.aside()), leader + " stands in somebody else");
            assertTrue(
                    names.add(PlainTextComponentSerializer.plainText().serialize(leader.name(TestMessages.bundled()))));
            assertEquals(leader, Leader.byId(leader.id()).orElseThrow());
        }
        for (Leader.Home home : Leader.Home.values()) {
            assertFalse(Leader.in(home).isEmpty(), "nobody is in " + home);
        }
    }

    @Test
    void theFirstOneStandsWhereTheBuildingSays() {
        Location place = new Location(null, 4.5, 65, 25.5, 90f, 0f);
        assertEquals(place, Leader.ARES.beside(place));
    }
}
