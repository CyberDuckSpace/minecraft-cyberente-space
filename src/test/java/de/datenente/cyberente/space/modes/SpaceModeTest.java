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
package de.datenente.cyberente.space.modes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.configuration.WorldsConfig;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.modes.PlayModes;
import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.waiting.PlayerData;
import de.datenente.cyberente.utils.worlds.WorldTypes;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.logging.Logger;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataContainer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SpaceModeTest {

    @TempDir
    Path folder;

    private final Logger logger = Logger.getAnonymousLogger();

    /** Core changes the inventory after the world, on Folia up to a second later: until then he trades with that of Space. */
    @Test
    void forAPlayerTheInventoryCountsForAWorldItsGroup() {
        PlayModes modes = new PlayModes(this.logger, mock(Messages.class));
        modes.start(new WorldsConfig(this.logger, this.folder, new WorldTypes()));
        modes.register("game", "Game", List.of("arena"));
        SpaceMode space = new SpaceMode(modes, Optional::empty, Optional::empty);
        World arena = mock(World.class);
        when(arena.getName()).thenReturn("arena");
        World moon = mock(World.class);
        when(moon.getName()).thenReturn("moon");
        Player player = mock(Player.class);
        when(player.getUniqueId()).thenReturn(UUID.randomUUID());
        when(player.getWorld()).thenReturn(arena);
        Map<NamespacedKey, Object> data = new HashMap<>();
        PersistentDataContainer container = PlayerData.container(data);
        when(player.getPersistentDataContainer()).thenReturn(container);

        assertTrue(space.hasTrade(moon));
        assertFalse(space.hasTrade(arena));
        assertTrue(space.hasTrade(player));

        // While he has the inventory of /build, but not while that is one of other worlds
        data.put(SpaceKeys.of("inventory_group"), "space");
        PersistentDataContainer things = PlayerData.container(Map.of(SpaceKeys.of("group"), "space"));
        data.put(SpaceKeys.of("put_away"), things);
        assertFalse(space.hasTrade(player));
        assertEquals("build.no-trade", space.noTradeKey(player));
        data.put(SpaceKeys.of("inventory_group"), "other");
        assertTrue(space.hasTrade(player));

        modes.carries(player, "game");
        assertEquals("mode.only-space", space.noTradeKey(player));
        assertFalse(space.hasTrade(player));
    }
}
