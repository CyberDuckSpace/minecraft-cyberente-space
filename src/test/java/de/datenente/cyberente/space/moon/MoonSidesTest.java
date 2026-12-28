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

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.lobby.LobbyGenerator;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.World;
import org.junit.jupiter.api.Test;

class MoonSidesTest {

    @Test
    void theSidesTakeTurnsAroundTheStation() {
        assertTrue(MoonSides.isDaySide(0));
        assertTrue(MoonSides.isDaySide(-500));
        assertTrue(MoonSides.isDaySide(499));
        assertFalse(MoonSides.isDaySide(500));
        assertFalse(MoonSides.isDaySide(-501));
        assertTrue(MoonSides.isDaySide(2000));
    }

    @Test
    void theMainStationHasNoClockEither() {
        Messages messages = mock(Messages.class);
        when(messages.text(any())).thenReturn(Component.empty());
        World lobby = mock(World.class);
        when(lobby.getGenerator()).thenReturn(mock(LobbyGenerator.class));
        Location inside = new Location(lobby, 0, 100, 0);
        assertNotNull(new MoonSides(messages, () -> false, () -> true).bar(inside));
        assertNull(new MoonSides(messages, () -> false, () -> false).bar(inside), "switched off");
    }
}
