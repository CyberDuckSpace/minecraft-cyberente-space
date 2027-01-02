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
package de.datenente.cyberente.space.worlds;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.bukkit.util.Transformation;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

class ParachutesTest {

    private static final Vector3f MIDDLE = new Vector3f(0.5f);

    private static Vector3f middle(Parachutes.Part part, float scale) {
        Transformation shown = part.at(scale);
        Vector3f middle = new Vector3f(MIDDLE).mul(shown.getScale());
        return shown.getLeftRotation().transform(middle).add(shown.getTranslation());
    }

    @Test
    void everyPartIsDrawnAroundItsMiddle() {
        for (Parachutes.Part part : Parachutes.model()) {
            assertTrue(middle(part, 1).distance(part.middle()) < 1e-4, "off: " + part);
            assertTrue(middle(part, 0.5f).distance(new Vector3f(part.middle()).mul(0.5f)) < 1e-4, "folded: " + part);
        }
    }

    @Test
    void theStringsReachFromTheShouldersToTheEdge() {
        List<Parachutes.Part> strings = Parachutes.model().stream()
                .filter(part -> part.size().x() < 0.1f)
                .toList();
        assertEquals(4, strings.size());
        for (Parachutes.Part string : strings) {
            Vector3f half =
                    string.turn().transform(new Vector3f(0, string.size().y() / 2, 0));
            assertEquals(-0.4f, new Vector3f(string.middle()).sub(half).y(), 1e-4);
        }
    }

    @Test
    void theCanopyIsSymmetric() {
        Vector3f sum = new Vector3f();
        Parachutes.model()
                .forEach(part -> sum.add(part.middle().x(), 0, part.middle().z()));
        assertTrue(sum.length() < 1e-4);
    }
}
