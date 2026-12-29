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
import static org.mockito.ArgumentMatchers.anyFloat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;

import java.util.List;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

class HornSpeakerTest {

    static final List<HornTune.Note> NOTES = List.of(new HornTune.Note(12, 2));

    @Test
    void onlyPlayersWithThePackHearThePackSound() {
        HornTune withPack = new HornTune("block.note_block.bit", 1f, NOTES, "cyberente:vehicle/horn.siren");
        assertTrue(HornSpeaker.usesPackSound(withPack, true));
        assertFalse(HornSpeaker.usesPackSound(withPack, false));
    }

    @Test
    void hornsWithoutPackSoundAlwaysPlayTheNotes() {
        HornTune notesOnly = new HornTune("block.note_block.bit", 1f, NOTES);
        assertFalse(notesOnly.hasPackSound());
        assertFalse(HornSpeaker.usesPackSound(notesOnly, true));
    }

    /** At a place it would stay behind while the ship flies on. */
    @Test
    void theSoundMovesAlongWithTheVehicle() {
        HornTune tune = new HornTune("block.note_block.bit", 1f, NOTES, "cyberente:vehicle/horn.siren");
        Player player = mock();
        Entity seat = mock();
        new HornSpeaker(listener -> true).playTo(player, seat, tune, NOTES, true);
        verify(player).playSound(seat, "cyberente:vehicle/horn.siren", 1f, 1f);
        new HornSpeaker(listener -> false).playTo(player, seat, tune, NOTES, true);
        verify(player).playSound(eq(seat), eq("block.note_block.bit"), eq(1f), anyFloat());
        verifyNoMoreInteractions(player);
    }

    @Test
    void louderHornsAreHeardFarther() {
        assertEquals(16.0, HornSpeaker.range(new HornTune("x", 0.5f, NOTES)));
        assertEquals(40.0, HornSpeaker.range(new HornTune("x", 2.5f, NOTES)));
    }
}
