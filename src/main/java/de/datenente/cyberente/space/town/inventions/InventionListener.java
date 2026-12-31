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
package de.datenente.cyberente.space.town.inventions;

import de.datenente.cyberente.platform.BedrockPlayers;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

/**
 * A right click with quackophone or duckling uses it. On Bedrock a right click into the air does not arrive: there a tap does
 * it.
 */
final class InventionListener implements Listener {

    private final BedrockPlayers bedrockPlayers;
    private final Quackophone quackophone;
    private final Ducklings ducklings;

    InventionListener(BedrockPlayers bedrockPlayers, Quackophone quackophone, Ducklings ducklings) {
        this.bedrockPlayers = bedrockPlayers;
        this.quackophone = quackophone;
        this.ducklings = ducklings;
    }

    /** Clicks into the air arrive as cancelled. */
    @EventHandler(priority = EventPriority.LOW)
    public void onUse(PlayerInteractEvent event) {
        EquipmentSlot hand = event.getHand();
        ItemStack item = event.getItem();
        Invention invention = InventionItems.of(item).orElse(null);
        if (hand == null || invention == null) return;
        if (invention != Invention.QUACKOPHONE && invention != Invention.WIND_UP_DUCKLING) return;
        Player player = event.getPlayer();
        if (event.getAction().isLeftClick()
                ? !this.bedrockPlayers.isBedrock(player)
                : !event.getAction().isRightClick()) {
            return;
        }
        // Doors and chests open as with any other item
        Block block = event.getClickedBlock();
        if (block != null && block.getType().isInteractable() && !player.isSneaking()) return;
        event.setUseInteractedBlock(Event.Result.DENY);
        event.setUseItemInHand(Event.Result.DENY);
        if (invention == Invention.QUACKOPHONE) this.quackophone.use(player, item);
        else this.ducklings.use(player, item);
    }
}
