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
package de.datenente.cyberente.space.moon;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.bukkit.util.Transformation;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

class CowHelmetTest {

    static final float DELTA = 1e-4f;

    /** The center of the helmet relative to where passengers ride. */
    static Vector3f center(float yaw) {
        Transformation transformation = CowHelmet.transformation(yaw);
        Vector3f half = new Vector3f(CowHelmet.SIZE / 2f);
        return transformation.getLeftRotation().transform(half).add(transformation.getTranslation());
    }

    @Test
    void theHelmetIsAroundTheHeadInFrontOfTheCow() {
        Vector3f center = center(0f);
        assertEquals(0f, center.x, DELTA);
        assertEquals(CowHelmet.HEAD_HEIGHT - CowHelmet.PASSENGER_HEIGHT, center.y, DELTA);
        assertEquals(CowHelmet.HEAD_FORWARD, center.z, DELTA);
    }

    @Test
    void theCoatIsOnTheBodyAndEndsBehindTheHelmet() {
        Transformation coat = CowHelmet.coatTransformation(0f);
        Vector3f middle = coat.getTranslation();
        assertEquals(CowHelmet.COAT_HEIGHT - CowHelmet.PASSENGER_HEIGHT, middle.y, DELTA);
        assertEquals(-CowHelmet.COAT_BACK, middle.z, DELTA);
        float front = middle.z + coat.getScale().z / 2;
        // The head of a cow is half a block wide
        assertTrue(front < CowHelmet.HEAD_FORWARD - 0.2f, "over the head: " + front);
        assertEquals(CowHelmet.COAT_BACK, CowHelmet.coatTransformation(90f).getTranslation().x, DELTA);
    }

    @Test
    void theHelmetTurnsWithTheCow() {
        // Yaw 90 looks towards -X
        Vector3f center = center(90f);
        assertEquals(-CowHelmet.HEAD_FORWARD, center.x, DELTA);
        assertEquals(0f, center.z, DELTA);
    }
}
