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
package de.datenente.cyberente.space.flags;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyFloat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.messages.Messages;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.junit.jupiter.api.Test;

/** Where nobody may build, flags are neither hung up nor taken down. */
class FlagProtectionTest {

    private final FlagRegistry registry = mock();
    private final FlagItem item = mock();
    private final Player player = mock();
    private final FlagListener listener = new FlagListener(
            this.registry, mock(FlagDesigns.class), this.item, mock(Messages.class), () -> true, (who, block) -> false);

    @Test
    void nothingIsHungUp() {
        PlayerInteractEvent event = mock();
        when(event.getAction()).thenReturn(Action.RIGHT_CLICK_BLOCK);
        when(event.getHand()).thenReturn(EquipmentSlot.HAND);
        when(event.useInteractedBlock()).thenReturn(Event.Result.DEFAULT);
        when(event.getClickedBlock()).thenReturn(mock(Block.class));
        when(event.getPlayer()).thenReturn(this.player);
        when(this.player.hasPermission(FlagListener.PERMISSION)).thenReturn(true);
        when(this.item.read(any())).thenReturn(Optional.of(new FlagItem.Data("de", 1, 1)));

        this.listener.onInteract(event);

        verify(event).setCancelled(true);
        verify(this.registry, never()).place(any(), any(), any(), any(), any(), anyFloat());
    }

    @Test
    void nothingIsTakenDown() {
        when(this.player.getWorld()).thenReturn(mock(World.class));
        FlagData flag = mock();
        when(flag.id()).thenReturn(UUID.randomUUID());

        this.listener.breakByHand(this.player, flag);

        verify(this.registry, never()).remove(any(), any());
    }
}
