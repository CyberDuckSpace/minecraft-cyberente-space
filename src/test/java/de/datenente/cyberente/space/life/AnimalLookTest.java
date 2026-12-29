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
package de.datenente.cyberente.space.life;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.datenente.cyberente.space.life.AnimalLook.Pose;
import de.datenente.cyberente.space.life.VerdaniaAnimal.Part;
import java.util.HashSet;
import java.util.Set;
import org.bukkit.util.Transformation;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** The parts sit where they belong, wherever the animal looks. */
class AnimalLookTest {

    private static final float CLOSE = 1e-5f;

    private static void isAt(Vector3f place, double x, double y, double z) {
        assertEquals(x, place.x, CLOSE, "x of " + place);
        assertEquals(y, place.y, CLOSE, "y of " + place);
        assertEquals(z, place.z, CLOSE, "z of " + place);
    }

    /** Seen from the ground below the animal. */
    private static Vector3f place(VerdaniaAnimal animal, Part part, Pose pose) {
        Transformation riding = AnimalLook.transformation(animal.look(), part, pose);
        double yaw = Math.toRadians(-pose.body());
        float forward = animal.look().seatForward();
        return new Vector3f(riding.getTranslation())
                .add((float) Math.sin(yaw) * forward, animal.look().seatHeight(), (float) Math.cos(yaw) * forward);
    }

    @ParameterizedTest
    @EnumSource(VerdaniaAnimal.class)
    void straightAheadEverythingIsWhereItSays(VerdaniaAnimal animal) {
        for (Part part : animal.look().parts()) {
            isAt(place(animal, part, new Pose(0, 0, 0)), 0, part.height(), part.forward());
            // Yaw 90 looks to the west
            isAt(place(animal, part, new Pose(90, 90, 0)), -part.forward(), part.height(), 0);
        }
    }

    @Test
    void onlyWhatIsOnTheHeadTurnsWithIt() {
        VerdaniaAnimal deer = VerdaniaAnimal.CRYSTAL_DEER;
        Part antlers = deer.look().parts().getFirst();
        Part back = deer.look().parts().getLast();
        Pose aside = new Pose(0, 90, 0);
        float neck = antlers.neck().forward();
        isAt(place(deer, antlers, aside), neck - antlers.forward(), antlers.height(), neck);
        isAt(place(deer, back, aside), 0, back.height(), back.forward());
    }

    @Test
    void lookingDownTheAntlersComeForward() {
        VerdaniaAnimal deer = VerdaniaAnimal.CRYSTAL_DEER;
        Part antlers = deer.look().parts().getFirst();
        Vector3f down = place(deer, antlers, new Pose(0, 0, 40));
        assertTrue(down.y < antlers.height() && down.z > antlers.forward(), down.toString());
    }

    /** The pack knows one look for each block. */
    @Test
    void eachPartHasABlockAndANameOfItsOwn() {
        Set<Object> seen = new HashSet<>();
        for (VerdaniaAnimal animal : VerdaniaAnimal.values()) {
            for (Part part : animal.look().parts()) {
                assertTrue(seen.add(part.material()), part.toString());
                assertTrue(seen.add(part.name()), part.toString());
            }
        }
    }
}
