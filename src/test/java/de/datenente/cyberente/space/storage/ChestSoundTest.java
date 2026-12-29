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
package de.datenente.cyberente.space.storage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

class ChestSoundTest {

    @Test
    void everyBlockHasItsOwn() {
        assertEquals(ChestSound.CHEST, ChestSound.of(Material.CHEST));
        assertEquals(ChestSound.ENDER_CHEST, ChestSound.of(Material.ENDER_CHEST));
        assertEquals(ChestSound.BARREL, ChestSound.of(Material.BARREL));
    }

    @Test
    void aStorageIsHeardWhenItCloses() {
        Player player = mock();
        Location place = mock();
        Block block = mock();
        when(place.getBlock()).thenReturn(block);
        when(block.getType()).thenReturn(Material.ENDER_CHEST);
        StorageView view = mock();
        when(view.place()).thenReturn(place);
        Inventory inventory = mock();
        when(inventory.getHolder(false)).thenReturn(view);
        InventoryCloseEvent event = mock();
        when(event.getPlayer()).thenReturn(player);
        when(event.getInventory()).thenReturn(inventory);
        when(event.getReason()).thenReturn(InventoryCloseEvent.Reason.PLAYER);
        StorageListener listener = new StorageListener(mock(), mock(), mock(), mock(StorageDesk.class), () -> true);
        try (MockedStatic<Bukkit> server = mockStatic(Bukkit.class)) {
            server.when(() -> Bukkit.isOwnedByCurrentRegion(any(Location.class)))
                    .thenReturn(true);
            listener.onClose(event);
        }
        verify(player).playSound(player, "minecraft:block.ender_chest.close", 0.6f, 1);
    }
}
