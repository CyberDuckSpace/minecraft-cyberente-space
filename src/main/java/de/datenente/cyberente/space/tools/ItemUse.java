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

import de.datenente.cyberente.platform.BedrockPlayers;
import org.bukkit.block.Block;
import org.bukkit.event.Event;
import org.bukkit.event.player.PlayerInteractEvent;

/**
 * Whether a click uses an item that works at once. If so, the click does nothing else. Ask only when one of these items is in
 * the hand, also for cancelled clicks: those into the air arrive like that.
 */
public final class ItemUse {

    private ItemUse() {}

    /** On Bedrock a right click into the air does not arrive, so the item only works on a block there. */
    public static boolean byRightClick(PlayerInteractEvent event) {
        return event.getAction().isRightClick() && takesClick(event);
    }

    /** On Bedrock a right click into the air does not arrive: there a tap does it as well. */
    public static boolean byRightClickOrTap(PlayerInteractEvent event, BedrockPlayers bedrockPlayers) {
        boolean isUse = event.getAction().isLeftClick()
                ? bedrockPlayers.isBedrock(event.getPlayer())
                : event.getAction().isRightClick();
        return isUse && takesClick(event);
    }

    private static boolean takesClick(PlayerInteractEvent event) {
        // Doors and chests open as with any other item
        Block block = event.getClickedBlock();
        if (block != null
                && block.getType().isInteractable()
                && !event.getPlayer().isSneaking()) return false;
        event.setUseInteractedBlock(Event.Result.DENY);
        event.setUseItemInHand(Event.Result.DENY);
        return true;
    }
}
