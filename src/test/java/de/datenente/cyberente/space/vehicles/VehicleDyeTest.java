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
import de.datenente.cyberente.space.vehicles.model.CarColors;
import de.datenente.cyberente.space.vehicles.owners.Owners;
import java.util.Locale;
import java.util.Optional;
import org.bukkit.DyeColor;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Pig;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class VehicleDyeTest {

    private final Player player = mock(Player.class);
    private final PlayerInventory inventory = mock(PlayerInventory.class);
    private final ItemStack held = mock(ItemStack.class);
    private final Vehicle vehicle = mock(Vehicle.class);
    private final Owners owners = mock(Owners.class);
    private final VehicleDye dye = new VehicleDye(TestMessages.bundled(), this.owners);

    @BeforeEach
    void redCarOfThePlayer() {
        when(this.player.getInventory()).thenReturn(this.inventory);
        when(this.player.getGameMode()).thenReturn(GameMode.SURVIVAL);
        when(this.player.getWorld()).thenReturn(mock(World.class));
        when(this.inventory.getItemInMainHand()).thenReturn(this.held);
        when(this.held.getType()).thenReturn(Material.BLUE_DYE);
        when(this.vehicle.seat()).thenReturn(mock(Pig.class));
        when(this.vehicle.color()).thenReturn("red");
        when(this.owners.mayUse(this.player, this.vehicle)).thenReturn(true);
    }

    @Test
    void whoeverMayUseItUsesUpOneDye() {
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
    void othersPaintNothing() {
        when(this.owners.mayUse(this.player, this.vehicle)).thenReturn(false);
        assertFalse(this.dye.use(this.player, this.vehicle));
        verify(this.vehicle, never()).setColor(any());
        verify(this.held, never()).subtract();
    }

    @Test
    void nothingIsWasted() {
        when(this.vehicle.color()).thenReturn("blue");
        assertFalse(this.dye.use(this.player, this.vehicle), "it is blue already");
        verify(this.vehicle, never()).setColor(any());
        verify(this.held, never()).subtract();
    }

    @ParameterizedTest
    @EnumSource
    void everyDyeHasItsColour(DyeColor color) {
        when(this.vehicle.color()).thenReturn(null);
        when(this.held.getType()).thenReturn(Material.valueOf(color.name() + "_DYE"));
        assertTrue(this.dye.use(this.player, this.vehicle));
        String name = color.name().toLowerCase(Locale.ROOT);
        verify(this.vehicle).setColor(name);
        assertEquals(Material.valueOf(color.name() + "_CONCRETE"), CarColors.BLOCKS.get(name));
    }

    @Test
    void onlyDyesAreDyes() {
        when(this.held.getType()).thenReturn(Material.STICK);
        assertFalse(this.dye.use(this.player, this.vehicle));
        when(this.held.getType()).thenReturn(Material.LIGHT_BLUE_DYE);
        assertEquals(Optional.of("light_blue"), VehicleDye.color(this.held));
    }
}
