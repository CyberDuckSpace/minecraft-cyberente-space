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
package de.datenente.cyberente.space.suit.modules;

import static org.junit.jupiter.api.Assertions.assertEquals;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.TestMessages;
import de.datenente.cyberente.space.suit.SuitPiece;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class SuitModuleTest {

    @Test
    void everyPieceHasItsModules() {
        assertEquals(
                List.of(SuitModule.NIGHT_VISION, SuitModule.SCANNER, SuitModule.AIR), SuitModule.of(SuitPiece.HELMET));
        assertEquals(
                List.of(SuitModule.BACKPACK, SuitModule.JETPACK, SuitModule.SHIELD),
                SuitModule.of(SuitPiece.CHESTPLATE));
        assertEquals(
                List.of(SuitModule.SPEED, SuitModule.MINING, SuitModule.SWIMMING), SuitModule.of(SuitPiece.LEGGINGS));
        assertEquals(
                List.of(SuitModule.JUMP_JETS, SuitModule.SOFT_LANDING, SuitModule.MAGNET),
                SuitModule.of(SuitPiece.BOOTS));
    }

    @Test
    void everyLevelIsExplained() {
        Messages messages = TestMessages.bundled();
        for (SuitModule module : SuitModule.values()) {
            assertEquals(
                    SuitModule.MAX_LEVEL, messages.rawLines(module.levelsKey()).size(), module.id());
        }
    }

    @Test
    void modulesAreFoundByTheirId() {
        for (SuitModule module : SuitModule.values()) {
            assertEquals(Optional.of(module), SuitModule.find(module.id()));
        }
        assertEquals(Optional.empty(), SuitModule.find("engine"));
    }
}
