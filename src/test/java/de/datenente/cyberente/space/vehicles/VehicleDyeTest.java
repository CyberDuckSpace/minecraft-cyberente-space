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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.space.TestMessages;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Pig;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class VehicleDyeTest {

    private static final UUID ME = new UUID(0, 1);
    private static final UUID OTHER = new UUID(0, 2);

    private final Player player = mock(Player.class);
    private final PlayerInventory inventory = mock(PlayerInventory.class);
    private final ItemStack held = mock(ItemStack.class);
    private final Vehicle vehicle = mock(Vehicle.class);
    private final VehicleTools tools = mock(VehicleTools.class);
    private final VehicleDye dye = new VehicleDye(TestMessages.bundled());

    @BeforeEach
    void redCarOfThePlayer() {
        when(this.player.getUniqueId()).thenReturn(ME);
        when(this.player.getInventory()).thenReturn(this.inventory);
        when(this.player.getGameMode()).thenReturn(GameMode.SURVIVAL);
        when(this.player.getWorld()).thenReturn(mock(World.class));
        when(this.inventory.getItemInMainHand()).thenReturn(this.held);
        when(this.held.getType()).thenReturn(Material.BLUE_DYE);
        when(this.vehicle.tools()).thenReturn(this.tools);
        when(this.vehicle.seat()).thenReturn(mock(Pig.class));
        when(this.vehicle.color()).thenReturn("red");
        when(this.vehicle.owner()).thenReturn(ME);
    }

    @Test
    void theOwnerUsesUpOneDye() {
        assertTrue(this.dye.use(this.player, this.vehicle));
        verify(this.vehicle).setColor("blue");
        verify(this.held).subtract();
    }

    @Test
    void creativeUsesUpNothing() {
        when(this.player.getGameMode()).thenReturn(GameMode.CREATIVE);
        assertTrue(this.dye.use(this.player, this.vehicle));
        verify(this.held, never()).subtract();
    }

    @Test
    void othersOnlyPaintWhatTheyDroveLast() {
        when(this.vehicle.owner()).thenReturn(OTHER);
        assertFalse(this.dye.use(this.player, this.vehicle));
        verify(this.vehicle, never()).setColor(any());
        when(this.tools.lastDriver()).thenReturn(ME);
        assertTrue(this.dye.use(this.player, this.vehicle));
    }

    @Test
    void nothingIsWasted() {
        when(this.vehicle.color()).thenReturn("blue");
        assertFalse(this.dye.use(this.player, this.vehicle), "it is blue already");
        when(this.held.getType()).thenReturn(Material.BROWN_DYE);
        assertTrue(this.dye.use(this.player, this.vehicle), "the player hears that there is no such colour");
        verify(this.vehicle, never()).setColor(any());
        verify(this.held, never()).subtract();
    }

    @Test
    void onlyDyesAreDyes() {
        when(this.held.getType()).thenReturn(Material.STICK);
        assertFalse(this.dye.use(this.player, this.vehicle));
        when(this.held.getType()).thenReturn(Material.LIGHT_BLUE_DYE);
        assertEquals(Optional.of("light_blue"), VehicleDye.color(this.held));
    }
}
