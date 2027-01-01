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
package de.datenente.cyberente.space.tools;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import org.bukkit.block.Block;
import org.bukkit.block.Crafter;
import org.bukkit.event.block.CrafterCraftEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.inventory.CraftingInventory;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;

class CraftingGuardTest {

    private final ItemStack cell = mock();
    private final ItemStack crate = mock();
    private final ItemStack paper = mock();
    private final CraftingGuard guard =
            new CraftingGuard(List.of(item -> item == this.cell, item -> item == this.crate));

    private CraftingInventory craft(ItemStack... grid) {
        CraftingInventory inventory = mock();
        when(inventory.getMatrix()).thenReturn(grid);
        PrepareItemCraftEvent event = mock();
        when(event.getInventory()).thenReturn(inventory);
        this.guard.onCraft(event);
        return inventory;
    }

    private CrafterCraftEvent crafter(ItemStack... grid) {
        Inventory inventory = mock();
        when(inventory.getContents()).thenReturn(grid);
        Crafter crafter = mock();
        when(crafter.getInventory()).thenReturn(inventory);
        Block block = mock();
        when(block.getState(false)).thenReturn(crafter);
        CrafterCraftEvent event = mock();
        when(event.getBlock()).thenReturn(block);
        this.guard.onCrafter(event);
        return event;
    }

    @Test
    void nothingIsMadeOfOurs() {
        verify(craft(null, this.paper, this.cell)).setResult(null);
        verify(craft(this.crate)).setResult(null);
        verify(crafter(null, this.crate)).setCancelled(true);
    }

    @Test
    void everythingElseIsCraftedAsUsual() {
        verify(craft(null, this.paper), never()).setResult(any());
        verify(crafter(null, this.paper), never()).setCancelled(true);
    }
}
