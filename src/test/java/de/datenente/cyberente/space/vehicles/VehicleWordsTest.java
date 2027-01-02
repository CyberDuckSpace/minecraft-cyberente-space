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
package de.datenente.cyberente.space.vehicles;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.space.vehicles.controls.VehicleAction;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

class VehicleWordsTest {

    private final VehicleWords words = new VehicleWords();
    private final Player player = mock(Player.class);

    VehicleWordsTest() {
        when(this.player.getUniqueId()).thenReturn(UUID.randomUUID());
    }

    @Test
    void aPilotOnlySeesWhatTheShipCanDo() {
        this.words.got(this.player, Set.of("honk", "fly"));
        assertTrue(this.words.offers(this.player, "honk"));
        assertFalse(this.words.offers(this.player, "beam"));
        this.words.lost(this.player);
        assertTrue(this.words.offers(this.player, "beam"), "the command says that it needs a ship");
    }

    @Test
    void theClientOnlyHearsOfChanges() {
        this.words.lost(this.player);
        this.words.got(this.player, Set.of("honk"));
        this.words.got(this.player, Set.of("honk"));
        verify(this.player, times(1)).updateCommands();
        this.words.lost(this.player);
        verify(this.player, times(2)).updateCommands();
    }

    @Test
    void everyActionHasItsWord() {
        assertEquals(
                List.of(
                        "beam", "rocket", "flash", "laser", "animals", "bite", "cargo", "up", "down", "honk", "fly",
                        "menu"),
                VehicleAction.words());
    }
}
