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
package de.datenente.cyberente.space.vehicles.ship.animals;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.lobby.LobbyGenerator;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.ItemSpawnEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

/** Sets down the animals that players carry as items, see {@link AnimalItems}. */
public final class AnimalItemListener implements Listener {

    private final AnimalItems animals;
    private final Messages messages;

    public AnimalItemListener(AnimalItems animals, Messages messages) {
        this.animals = animals;
        this.messages = messages;
    }

    /** Where players may not build, the event is cancelled before. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onUse(PlayerInteractEvent event) {
        Block clicked = event.getClickedBlock();
        EquipmentSlot hand = event.getHand();
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || clicked == null || hand == null) return;
        byte[] picture = AnimalItems.read(event.getItem()).orElse(null);
        if (picture == null) return;
        Player player = event.getPlayer();
        // Into a chest
        if (clicked.getType().isInteractable() && !player.isSneaking()) return;
        event.setCancelled(true);
        if (LobbyGenerator.isLobby(player.getWorld())) {
            this.messages.send(player, "ship.animals.not-at-station");
            return;
        }
        Location place = clicked.getRelative(event.getBlockFace()).getLocation().add(0.5, 0, 0.5);
        if (!place.getBlock().isPassable()) return;
        place.setYaw(player.getYaw() + 180);
        // First the item, so that it can never be there twice; also in creative mode
        ItemStack item = event.getItem().clone();
        player.getInventory().setItem(hand, null);
        Entity animal = this.animals.spawn(picture, place);
        if (animal == null) player.getInventory().setItem(hand, item);
        else if (animal instanceof LivingEntity living) living.setNoDamageTicks(20);
    }

    /** Like a ship with a load: it survives fire, explosions and a long time on the ground. */
    @EventHandler(ignoreCancelled = true)
    public void onDrop(ItemSpawnEvent event) {
        if (AnimalItems.read(event.getEntity().getItemStack()).isEmpty()) return;
        event.getEntity().setUnlimitedLifetime(true);
        event.getEntity().setInvulnerable(true);
    }
}
