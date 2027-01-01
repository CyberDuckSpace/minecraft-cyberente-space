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
package de.datenente.cyberente.space.town.residents;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.datenente.cyberente.space.town.residents.DuckAnimation.Activity;
import de.datenente.cyberente.space.town.residents.DuckAnimation.Pose;
import java.util.List;
import java.util.stream.IntStream;
import org.bukkit.util.Transformation;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class DuckAnimationTest {

    private static List<Integer> frames(Activity activity, int ticks) {
        return IntStream.range(0, ticks)
                .map(tick -> DuckAnimation.at(activity, tick).frame())
                .distinct()
                .boxed()
                .toList();
    }

    /** The numbers of the resource pack. */
    @Test
    void everyActivityHasItsFrames() {
        assertEquals(List.of(0), frames(Activity.STAND, 100));
        assertEquals(List.of(1, 2, 3, 4), frames(Activity.WALK, 100));
        assertEquals(List.of(5, 6), frames(Activity.SWIM, 100));
        assertEquals(List.of(7, 8, 0), frames(Activity.QUACK, 100));
        assertEquals(List.of(9), frames(Activity.SIT, 100));
    }

    @ParameterizedTest
    @EnumSource(Activity.class)
    void theBodyOnlySwaysALittle(Activity activity) {
        for (int tick = 0; tick < 100; tick++) {
            Pose pose = DuckAnimation.at(activity, tick);
            assertTrue(Math.abs(pose.roll()) <= 6 && Math.abs(pose.pitch()) <= 6 && pose.lift() < 0.1, pose.toString());
        }
    }

    /** Seen from where the displays ride, 1.4 blocks up and a little behind the middle. */
    @Test
    void theFeetStayWhereTheDuckIs() {
        for (float yaw : new float[] {0, 90, -135}) {
            Transformation look = DuckBody.transformation(DuckSize.DUCK, new Pose(1, 5, 3, 0), yaw);
            Vector3f feet = look.getLeftRotation()
                    .transform(new Vector3f(0, -0.5f, 0))
                    .add(look.getTranslation())
                    .add(0, 1.4f, -0.2f);
            assertTrue(feet.length() < 0.001, yaw + ": " + feet);
        }
    }

    /** An item looks forward with its north side, which a display turns to the south. West is 90 degrees. */
    @Test
    void theDuckLooksWhereItGoes() {
        Vector3f front = DuckBody.transformation(DuckSize.DUCK, new Pose(0, 0, 0, 0), 90)
                .getLeftRotation()
                .transform(new Vector3f(0, 0, 1));
        assertTrue(front.distance(-1, 0, 0) < 0.001, front.toString());
    }

    @Test
    void itTurnsOnTheShorterSide() {
        assertEquals(-170, DuckActor.turn(170, -170), 0.001);
        assertEquals(-22, DuckActor.turn(0, -90), 0.001);
        assertEquals(10, DuckActor.turn(5, 10), 0.001);
    }
}
