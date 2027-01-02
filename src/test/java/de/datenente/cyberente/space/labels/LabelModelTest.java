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
package de.datenente.cyberente.space.labels;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;

import de.datenente.cyberente.space.npc.PackPictures.Picture;
import de.datenente.cyberente.updater.Version;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.BlockFace;
import org.bukkit.util.Transformation;
import org.joml.Vector3f;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class LabelModelTest {

    private static final Picture LOOK = new Picture("town/trash_can", Version.of(7, 2, 0), Material.FLOWER_POT);

    private final World world = mock();

    /** Its front is in the north of the model, which the game shows turned around. */
    @ParameterizedTest
    @EnumSource(names = {"NORTH", "EAST", "SOUTH", "WEST"})
    void itLooksWhereItShould(BlockFace front) {
        Transformation place = new Label.Model(LOOK, front)
                .place(new Location(this.world, 3, 64, 5), new Location(this.world, 3.5, 65.5, 5.5));
        Vector3f shown = place.getLeftRotation().transform(new Vector3f(0, 0, 1));
        assertEquals(front.getModX(), shown.x(), 0.001);
        assertEquals(front.getModZ(), shown.z(), 0.001);
        assertEquals(-1, place.getTranslation().y(), 0.001);
    }
}
