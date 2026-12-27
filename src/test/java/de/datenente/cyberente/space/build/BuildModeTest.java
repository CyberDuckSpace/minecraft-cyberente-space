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
package de.datenente.cyberente.space.build;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.UUID;
import org.bukkit.entity.Player;
import org.bukkit.entity.Zombie;
import org.bukkit.event.player.PlayerQuitEvent;
import org.junit.jupiter.api.Test;

class BuildModeTest {

    @Test
    void itIsOffUntilSwitchedOnAndEndsWithThePermissionOrTheVisit() {
        BuildMode mode = new BuildMode();
        Player admin = mock(Player.class);
        when(admin.getUniqueId()).thenReturn(UUID.randomUUID());
        when(admin.hasPermission(BuildMode.PERMISSION)).thenReturn(true);
        assertFalse(mode.isOn(admin));
        assertFalse(mode.isOn(null));
        assertFalse(mode.isOn(mock(Zombie.class)));

        assertTrue(mode.toggle(admin));
        assertTrue(mode.isOn(admin));
        when(admin.hasPermission(BuildMode.PERMISSION)).thenReturn(false);
        assertFalse(mode.isOn(admin));
        when(admin.hasPermission(BuildMode.PERMISSION)).thenReturn(true);
        assertFalse(mode.toggle(admin));

        mode.toggle(admin);
        PlayerQuitEvent quit = mock(PlayerQuitEvent.class);
        when(quit.getPlayer()).thenReturn(admin);
        mode.onQuit(quit);
        assertFalse(mode.isOn(admin));
    }
}
