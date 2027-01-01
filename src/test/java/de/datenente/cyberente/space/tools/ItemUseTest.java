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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.platform.BedrockPlayers;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;

class ItemUseTest {

    private final Player player = mock();
    private final BedrockPlayers bedrockPlayers = mock();

    private PlayerInteractEvent click(Action action, @Nullable Boolean isDoor) {
        PlayerInteractEvent event = mock();
        when(event.getAction()).thenReturn(action);
        when(event.getPlayer()).thenReturn(this.player);
        if (isDoor == null) return event;
        Block block = mock();
        Material type = mock();
        when(block.getType()).thenReturn(type);
        when(type.isInteractable()).thenReturn(isDoor);
        when(event.getClickedBlock()).thenReturn(block);
        return event;
    }

    private static void assertTaken(boolean isTaken, PlayerInteractEvent event) {
        if (isTaken) {
            verify(event).setUseInteractedBlock(Event.Result.DENY);
            verify(event).setUseItemInHand(Event.Result.DENY);
        } else {
            verify(event, never()).setUseInteractedBlock(any());
            verify(event, never()).setUseItemInHand(any());
        }
    }

    private void assertUse(boolean isUse, PlayerInteractEvent event) {
        assertEquals(isUse, ItemUse.byRightClickOrTap(event, this.bedrockPlayers));
        assertTaken(isUse, event);
    }

    @Test
    void aRightClickUsesIt() {
        assertUse(true, click(Action.RIGHT_CLICK_AIR, null));
        assertUse(true, click(Action.RIGHT_CLICK_BLOCK, false));
        PlayerInteractEvent event = click(Action.RIGHT_CLICK_AIR, null);
        assertTrue(ItemUse.byRightClick(event));
        assertTaken(true, event);
    }

    @Test
    void doorsOpenUnlessHeSneaks() {
        assertUse(false, click(Action.RIGHT_CLICK_BLOCK, true));
        when(this.player.isSneaking()).thenReturn(true);
        assertUse(true, click(Action.RIGHT_CLICK_BLOCK, true));
    }

    @Test
    void aTapCountsOnlyOnBedrockAndWhereItIsWanted() {
        assertUse(false, click(Action.LEFT_CLICK_AIR, null));
        when(this.bedrockPlayers.isBedrock(this.player)).thenReturn(true);
        assertUse(true, click(Action.LEFT_CLICK_AIR, null));
        PlayerInteractEvent event = click(Action.LEFT_CLICK_AIR, null);
        assertFalse(ItemUse.byRightClick(event));
        assertTaken(false, event);
    }

    @Test
    void steppingOnAPlateIsNoClick() {
        assertUse(false, click(Action.PHYSICAL, true));
    }
}
