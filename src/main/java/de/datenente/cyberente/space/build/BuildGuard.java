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
package de.datenente.cyberente.space.build;

import com.destroystokyo.paper.event.player.PlayerPickupExperienceEvent;
import de.datenente.cyberente.menu.Menus;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.waiting.PutAway;
import de.datenente.cyberente.space.waiting.PutAway.Reason;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerExpChangeEvent;
import org.bukkit.event.player.PlayerPickupArrowEvent;
import org.bukkit.inventory.InventoryHolder;
import org.jspecify.annotations.Nullable;

/**
 * Nothing gets into the inventory of {@link BuildMode} or out of it, so at its end it can be thrown away: nobody loses
 * anything and nothing is there twice. Only blocks leave it, by building.
 */
public final class BuildGuard implements Listener {

    private final Messages messages;

    public BuildGuard(Messages messages) {
        this.messages = messages;
    }

    /** It is just gone. Given back, it could find no room and fall down after all. */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onDrop(PlayerDropItemEvent event) {
        if (PutAway.isOn(event.getPlayer(), Reason.BUILD)) event.getItemDrop().remove();
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onPickup(EntityPickupItemEvent event) {
        if (event.getEntity() instanceof Player player) keepOut(event, player);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onPickup(PlayerPickupArrowEvent event) {
        keepOut(event, event.getPlayer());
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onPickup(PlayerPickupExperienceEvent event) {
        keepOut(event, event.getPlayer());
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onExperience(PlayerExpChangeEvent event) {
        if (PutAway.isOn(event.getPlayer(), Reason.BUILD)) event.setAmount(0);
    }

    private static void keepOut(Cancellable event, Player player) {
        if (PutAway.isOn(player, Reason.BUILD)) event.setCancelled(true);
    }

    /** Chests, storages, workbenches and villagers. Menus only have buttons. */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onOpen(InventoryOpenEvent event) {
        if (!(event.getPlayer() instanceof Player player) || !PutAway.isOn(player, Reason.BUILD)) return;
        if (isMenu(event.getInventory().getHolder(false))) return;
        event.setCancelled(true);
        player.sendActionBar(this.messages.text("build.closed"));
    }

    private static boolean isMenu(@Nullable InventoryHolder holder) {
        return holder != null && holder.getClass().getPackage().equals(Menus.class.getPackage());
    }
}
